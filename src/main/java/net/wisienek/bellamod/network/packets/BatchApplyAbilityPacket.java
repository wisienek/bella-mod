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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Sent by the client to apply one or more staged ability level selections.
 *
 * For each entry the server will:
 * 1. Auto-approve all levels from (currentApproved+1) up to min(targetLevel,
 * 3).
 * 2. If targetLevel >= 4 (non-whitelisted): set that level as PENDING.
 * Costs are deducted incrementally. One save + one sync after all entries.
 */
public class BatchApplyAbilityPacket {

    public record BatchEntry(String templateId, int targetLevel) {
    }

    private final List<BatchEntry> entries;

    public BatchApplyAbilityPacket(List<BatchEntry> entries) {
        this.entries = entries;
    }

    public static void encode(BatchApplyAbilityPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.entries.size());
        for (BatchEntry e : packet.entries) {
            buf.writeUtf(e.templateId());
            buf.writeInt(e.targetLevel());
        }
    }

    public static BatchApplyAbilityPacket decode(FriendlyByteBuf buf) {
        int count = buf.readInt();
        if (count < 0 || count > 512) {
            return new BatchApplyAbilityPacket(List.of());
        }
        List<BatchEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(new BatchEntry(buf.readUtf(), buf.readInt()));
        }
        return new BatchApplyAbilityPacket(entries);
    }

    public static void handle(BatchApplyAbilityPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;

            PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());
            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();

            boolean anyChanged = false;

            for (BatchEntry entry : packet.entries) {
                AbilityTemplate template = manager.get(entry.templateId());
                if (template == null)
                    continue;

                if (!template.isWhitelisted(player.getUUID())) {
                    player.sendSystemMessage(
                            Component.translatable("bellamod.ability.selection.error.not_whitelisted"));
                    continue;
                }

                CharacterAbility existing = data.getAbilities().stream()
                        .filter(a -> entry.templateId().equals(a.getTemplateId())
                                && a.getStatus() == AbilityStatus.APPROVED)
                        .max(java.util.Comparator.comparingInt(CharacterAbility::getLevel))
                        .orElse(null);

                int currentLevel = existing != null ? existing.getLevel() : 0;

                if (entry.targetLevel() <= currentLevel || entry.targetLevel() > template.getMaxLevel())
                    continue;

                int autoApproveUpTo = template.effectiveAutoApproveUpTo();
                int pendingLevel = (entry.targetLevel() > autoApproveUpTo) ? entry.targetLevel() : 0;

                int pendingLimit = ServerConfig.getMaxPendingAbilities();
                if (pendingLevel > 0 && pendingLimit >= 0 && data.getPendingAbilityCount() >= pendingLimit) {
                    player.sendSystemMessage(Component.translatable(
                            "bellamod.ability.selection.error.pending_limit_reached", pendingLimit));
                    continue;
                }

                for (int lvl = currentLevel + 1; lvl <= entry.targetLevel(); lvl++) {
                    int cost = template.calculateCost(lvl);
                    if (data.getAvailableSkillPoints() < cost) {
                        player.sendSystemMessage(Component.translatable(
                                "bellamod.ability.selection.error.insufficient_points", cost,
                                data.getAvailableSkillPoints()));
                        break;
                    }

                    boolean thisLevelNeedsApproval = template.needsApproval(lvl);
                    data.setAvailableSkillPoints(data.getAvailableSkillPoints() - cost);

                    if (existing == null) {
                        data.getAbilities().removeIf(a -> entry.templateId().equals(a.getTemplateId())
                                && a.getStatus() == AbilityStatus.PENDING);

                        CharacterAbility newAbility = template.createAbility(lvl);
                        newAbility.setCost(cost);
                        newAbility.setStatus(thisLevelNeedsApproval ? AbilityStatus.PENDING : AbilityStatus.APPROVED);
                        data.addAbility(newAbility);
                        existing = newAbility;
                    } else {
                        existing.setLevel(lvl);
                        existing.setCost(existing.getCost() + cost);
                        existing.setStrengthModifier(template.calculateStrength(lvl));
                        existing.setAgilityModifier(template.calculateAgility(lvl));
                        existing.setIntelligenceModifier(template.calculateIntelligence(lvl));
                        existing.setStatus(thisLevelNeedsApproval ? AbilityStatus.PENDING : AbilityStatus.APPROVED);
                    }

                    if (thisLevelNeedsApproval) {
                        BellaMod.LOGGER.info("Player {} applied for ability: {} (level {})",
                                player.getName().getString(), template.getName(), lvl);
                        if (template.alwaysRequiresApproval()) {
                            data.setLastApplicationTime(entry.templateId(), System.currentTimeMillis());
                        }
                        break;
                    } else {
                        BellaMod.LOGGER.info("Player {} auto-approved ability: {} (level {})",
                                player.getName().getString(), template.getName(), lvl);
                    }
                }

                anyChanged = true;
            }

            if (anyChanged) {
                try {
                    data.recalculateStats();
                } catch (Exception e) {
                    BellaMod.LOGGER.error("Error recalculating stats after batch ability apply", e);
                }
                CharacterDataManager.getInstance().saveData(player.getUUID());
                NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
