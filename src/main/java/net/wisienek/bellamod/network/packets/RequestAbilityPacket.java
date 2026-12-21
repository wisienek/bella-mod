package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;

import java.util.function.Supplier;

public class RequestAbilityPacket {

    private final String templateId;
    private final int level;
    private final boolean isLevelUp;

    public RequestAbilityPacket(String templateId, int level, boolean isLevelUp) {
        this.templateId = templateId;
        this.level = level;
        this.isLevelUp = isLevelUp;
    }

    public static void encode(RequestAbilityPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.templateId);
        buf.writeInt(packet.level);
        buf.writeBoolean(packet.isLevelUp);
    }

    public static RequestAbilityPacket decode(FriendlyByteBuf buf) {
        return new RequestAbilityPacket(buf.readUtf(), buf.readInt(), buf.readBoolean());
    }

    public static void handle(RequestAbilityPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;

            PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());
            AbilityTemplate template = AbilityTemplateManager.getInstance().get(packet.templateId);
            if (template == null)
                return;

            if (!template.isWhitelisted(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("bellamod.ability.selection.error.not_whitelisted"));
                return;
            }

            CharacterAbility existing = packet.isLevelUp ? findExisting(data, packet.templateId) : null;

            if (packet.level < 1 || packet.level > template.getMaxLevel())
                return;

            if (packet.isLevelUp) {
                if (existing == null || existing.getLevel() >= packet.level)
                    return;
            }

            int cumulativeCost = 0;
            for (int i = 1; i <= packet.level; i++)
                cumulativeCost += template.calculateCost(i);
            int costToPay = (packet.isLevelUp && existing != null) ? cumulativeCost - existing.getCost()
                    : cumulativeCost;

            if (data.getAvailableSkillPoints() < costToPay)
                return;

            boolean needsApproval = template.needsApproval(packet.level);
            int limit = ServerConfig.getMaxPendingAbilities();
            if (needsApproval && limit >= 0 && data.getPendingAbilityCount() >= limit) {
                player.sendSystemMessage(Component.translatable(
                        "bellamod.ability.selection.error.pending_limit_reached", limit));
                return;
            }
            AbilityStatus newStatus = needsApproval ? AbilityStatus.PENDING : AbilityStatus.APPROVED;

            data.setAvailableSkillPoints(data.getAvailableSkillPoints() - costToPay);

            if (packet.isLevelUp) {
                applyLevelUp(existing, template, packet.level, cumulativeCost, newStatus, player);
            } else {
                applyNew(data, template, packet, cumulativeCost, newStatus, needsApproval, player);
            }

            data.recalculateStats();
            CharacterDataManager.getInstance().saveData(player.getUUID());
            NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
        });
        ctx.get().setPacketHandled(true);
    }

    private static CharacterAbility findExisting(PlayerCharacterData data, String templateId) {
        return data.getAbilities().stream()
                .filter(a -> templateId.equals(a.getTemplateId()))
                .findFirst().orElse(null);
    }

    private static void applyLevelUp(CharacterAbility existing, AbilityTemplate template, int level,
            int cumulativeCost, AbilityStatus status, ServerPlayer player) {
        int fromLevel = existing.getLevel();
        existing.setLevel(level);
        existing.setCost(cumulativeCost);
        existing.setStrengthModifier(template.calculateStrength(level));
        existing.setAgilityModifier(template.calculateAgility(level));
        existing.setIntelligenceModifier(template.calculateIntelligence(level));
        existing.setStatus(status);
        if (status == AbilityStatus.PENDING) {
            BellaMod.LOGGER.info("Player {} applied for ability level up: {} (level {} -> {})",
                    player.getName().getString(), template.getName(), fromLevel, level);
        } else {
            BellaMod.LOGGER.info("Player {} auto-approved ability level up: {} (level {} -> {})",
                    player.getName().getString(), template.getName(), fromLevel, level);
        }
    }

    private static void applyNew(PlayerCharacterData data, AbilityTemplate template, RequestAbilityPacket packet,
            int cumulativeCost, AbilityStatus status, boolean needsApproval, ServerPlayer player) {
        data.getAbilities().removeIf(a -> packet.templateId.equals(a.getTemplateId())
                && a.getStatus() == AbilityStatus.PENDING);
        CharacterAbility ability = template.createAbility(packet.level);
        ability.setCost(cumulativeCost);
        ability.setStatus(status);
        data.addAbility(ability);
        if (needsApproval && template.alwaysRequiresApproval()) {
            data.setLastApplicationTime(packet.templateId, System.currentTimeMillis());
        }
        if (status == AbilityStatus.PENDING) {
            BellaMod.LOGGER.info("Player {} applied for ability: {} (level {})",
                    player.getName().getString(), template.getName(), packet.level);
        } else {
            BellaMod.LOGGER.info("Player {} auto-approved ability: {} (level {})",
                    player.getName().getString(), template.getName(), packet.level);
        }
    }
}
