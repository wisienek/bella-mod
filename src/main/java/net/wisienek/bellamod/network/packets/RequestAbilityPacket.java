package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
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
            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            AbilityTemplate template = manager.get(packet.templateId);

            if (template == null) {
                // Template not found
                return;
            }

            if (!template.isWhitelisted(player.getUUID())) {
                player.sendSystemMessage(Component.translatable(
                        "bellamod.ability.selection.error.not_whitelisted"));
                return;
            }

            int limit = net.wisienek.bellamod.config.ServerConfig.getMaxPendingAbilities();
            if (limit >= 0 && data.getPendingAbilityCount() >= limit) {
                player.sendSystemMessage(Component.translatable(
                        "bellamod.ability.selection.error.pending_limit_reached", limit));
                return;
            }

            int cumulativeCost = 0;
            for (int i = 1; i <= packet.level; i++) {
                cumulativeCost += template.calculateCost(i);
            }

            int costToPay = cumulativeCost;
            if (packet.isLevelUp) {
                CharacterAbility existing = data.getAbilities().stream()
                        .filter(a -> packet.templateId.equals(a.getTemplateId()))
                        .findFirst()
                        .orElse(null);
                if (existing != null) {
                    costToPay = cumulativeCost - existing.getCost();
                }
            }

            if (data.getAvailableSkillPoints() < costToPay) {
                return;
            }

            data.setAvailableSkillPoints(data.getAvailableSkillPoints() - costToPay);

            boolean needsApproval;
            if (!template.getWhitelist().isEmpty()) {
                needsApproval = true;
            } else {
                needsApproval = (packet.level >= 4);
            }

            if (packet.isLevelUp) {
                // Level up existing ability
                CharacterAbility existing = data.getAbilities().stream()
                        .filter(a -> packet.templateId.equals(a.getTemplateId()))
                        .findFirst()
                        .orElse(null);

                if (existing != null) {
                    try {
                        int currentLevel = existing.getLevel();
                        if (currentLevel >= packet.level || packet.level > 5) {
                            // Invalid level
                            return;
                        }
                        existing.setLevel(packet.level);
                        existing.setCost(cumulativeCost);
                        existing.setStrengthModifier(template.calculateStrength(packet.level));
                        existing.setAgilityModifier(template.calculateAgility(packet.level));
                        existing.setIntelligenceModifier(template.calculateIntelligence(packet.level));
                        AbilityStatus newStatus = needsApproval
                                ? AbilityStatus.PENDING
                                : AbilityStatus.APPROVED;
                        existing.setStatus(newStatus);

                        if (newStatus == AbilityStatus.PENDING) {
                            BellaMod.LOGGER.info("Player {} applied for ability level up: {} (level {} -> {})",
                                    player.getName().getString(), template.getName(), currentLevel, packet.level);
                        } else {
                            BellaMod.LOGGER.info("Player {} auto-approved ability level up: {} (level {} -> {})",
                                    player.getName().getString(), template.getName(), currentLevel, packet.level);
                        }
                    } catch (Exception e) {
                        BellaMod.LOGGER.error("Error leveling up ability", e);
                        return;
                    }
                } else {
                    // Ability not found
                    return;
                }
            } else {
                // Create new ability
                // Remove any existing pending applications for this template (only store last)
                // This ensures we don't have duplicate pending requests for the same template
                data.getAbilities().removeIf(a -> {
                    String id = a.getTemplateId();
                    return packet.templateId.equals(id) && a.getStatus() == AbilityStatus.PENDING;
                });

                CharacterAbility ability = template.createAbility(packet.level);
                try {
                    ability.setCost(cumulativeCost);

                    AbilityStatus newStatus = needsApproval
                            ? AbilityStatus.PENDING
                            : AbilityStatus.APPROVED;
                    ability.setStatus(newStatus);

                    if (newStatus == AbilityStatus.PENDING) {
                        BellaMod.LOGGER.info("Player {} applied for ability: {} (level {})",
                                player.getName().getString(), template.getName(), packet.level);
                    } else {
                        BellaMod.LOGGER.info("Player {} auto-approved ability: {} (level {})",
                                player.getName().getString(), template.getName(), packet.level);
                    }
                } catch (Exception e) {
                    BellaMod.LOGGER.error("Error setting ability status", e);
                }
                data.addAbility(ability);

                // Store cooldown only for abilities that need approval (whitelisted abilities)
                // Default abilities don't have cooldown since levels 1-3 are auto-approved
                if (needsApproval && !template.getWhitelist().isEmpty()) {
                    data.setLastApplicationTime(packet.templateId, System.currentTimeMillis());
                }
            }

            try {
                data.recalculateStats();
            } catch (Exception e) {
                net.wisienek.bellamod.BellaMod.LOGGER.error("Error recalculating stats", e);
            }
            CharacterDataManager.getInstance().saveData(player.getUUID());
            NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
        });
        ctx.get().setPacketHandled(true);
    }
}
