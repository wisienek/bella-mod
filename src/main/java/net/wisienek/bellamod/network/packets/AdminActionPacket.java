package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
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
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.UUID;
import java.util.function.Supplier;

public class AdminActionPacket {
    public enum ActionType {
        ADD_PU, REMOVE_PU, APPROVE_ABILITY, REJECT_ABILITY, REMOVE_ABILITY, ADD_ABILITY_WITH_COST, ADD_ABILITY_FREE
    }

    private final UUID targetPlayerUUID;
    private final ActionType actionType;
    private final UUID abilityId;
    private final int amount;
    private final String templateId;
    private final int level;

    public AdminActionPacket(UUID targetPlayerUUID, ActionType actionType, UUID abilityId, int amount) {
        this.targetPlayerUUID = targetPlayerUUID;
        this.actionType = actionType;
        this.abilityId = abilityId;
        this.amount = amount;
        this.templateId = "";
        this.level = 1;
    }

    public AdminActionPacket(UUID targetPlayerUUID, ActionType actionType, String templateId, int level, boolean free) {
        this.targetPlayerUUID = targetPlayerUUID;
        this.actionType = free ? ActionType.ADD_ABILITY_FREE : ActionType.ADD_ABILITY_WITH_COST;
        this.abilityId = UUID.randomUUID();
        this.amount = 0;
        this.templateId = templateId;
        this.level = level;
    }

    public static void encode(AdminActionPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.targetPlayerUUID);
        buf.writeEnum(packet.actionType);
        buf.writeUUID(packet.abilityId);
        buf.writeInt(packet.amount);
        buf.writeUtf(packet.templateId);
        buf.writeInt(packet.level);
    }

    public static AdminActionPacket decode(FriendlyByteBuf buf) {
        UUID targetUUID = buf.readUUID();
        ActionType actionType = buf.readEnum(ActionType.class);
        UUID abilityId = buf.readUUID();
        int amount = buf.readInt();
        String templateId = buf.readUtf();
        int level = buf.readInt();

        if (actionType == ActionType.ADD_ABILITY_FREE || actionType == ActionType.ADD_ABILITY_WITH_COST) {
            return new AdminActionPacket(targetUUID, actionType, templateId, level,
                    actionType == ActionType.ADD_ABILITY_FREE);
        }
        return new AdminActionPacket(targetUUID, actionType, abilityId, amount);
    }

    public static void handle(AdminActionPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer admin = ctx.get().getSender();
            if (admin == null)
                return;

            if (!PermissionHandler.canEditAllProfiles(admin)) {
                admin.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            PlayerCharacterData data = CharacterDataManager.getInstance().getData(packet.targetPlayerUUID);
            if (data == null) {
                admin.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable("bellamod.admin.player_not_found"));
                return;
            }

            MinecraftServer server = admin.getServer();
            String targetName = packet.targetPlayerUUID.toString();
            if (server != null) {
                ServerPlayer targetPlayer = server.getPlayerList().getPlayer(packet.targetPlayerUUID);
                if (targetPlayer != null) {
                    targetName = targetPlayer.getName().getString();
                }
            }

            boolean changed = false;
            ActionType type = packet.actionType;

            if (type == ActionType.ADD_PU) {
                data.setAvailableSkillPoints(data.getAvailableSkillPoints() + packet.amount);
                BellaMod.LOGGER.info("Admin {} added {} PU to player {}",
                        admin.getName().getString(), packet.amount, targetName);
                changed = true;
            } else if (type == ActionType.REMOVE_PU) {
                int newAvailable = Math.max(0, data.getAvailableSkillPoints() - packet.amount);
                data.setAvailableSkillPoints(newAvailable);
                BellaMod.LOGGER.info("Admin {} removed {} PU from player {}",
                        admin.getName().getString(), packet.amount, targetName);
                changed = true;
            } else if (type == ActionType.APPROVE_ABILITY) {
                CharacterAbility ability = data.getAbilities().stream()
                        .filter(a -> a.getId().equals(packet.abilityId))
                        .findFirst()
                        .orElse(null);
                if (ability != null && ability.getStatus() == AbilityStatus.PENDING) {
                    ability.setStatus(AbilityStatus.APPROVED);
                    data.recalculateStats();
                    AbilityTemplateManager templateManager = AbilityTemplateManager.getInstance();
                    AbilityTemplate template = templateManager.get(ability.getTemplateId());
                    String abilityName = template != null ? template.getName() : ability.getTemplateId();
                    BellaMod.LOGGER.info("Admin {} approved ability {} (level {}) for player {}",
                            admin.getName().getString(), abilityName, ability.getLevel(), targetName);
                    changed = true;
                }
            } else if (type == ActionType.REJECT_ABILITY) {
                CharacterAbility rejectAbility = data.getAbilities().stream()
                        .filter(a -> a.getId().equals(packet.abilityId))
                        .findFirst()
                        .orElse(null);
                if (rejectAbility != null && rejectAbility.getStatus() == AbilityStatus.PENDING) {
                    data.setAvailableSkillPoints(data.getAvailableSkillPoints() + rejectAbility.getCost());
                    rejectAbility.setStatus(AbilityStatus.REJECTED);
                    String templateId = rejectAbility.getTemplateId();
                    if (templateId != null && !templateId.isEmpty()) {
                        data.clearApplicationCooldown(templateId);
                    }
                    data.recalculateStats();
                    AbilityTemplateManager templateManager = AbilityTemplateManager.getInstance();
                    AbilityTemplate template = templateManager.get(rejectAbility.getTemplateId());
                    String abilityName = template != null ? template.getName() : rejectAbility.getTemplateId();
                    BellaMod.LOGGER.info("Admin {} rejected ability {} (level {}) for player {}",
                            admin.getName().getString(), abilityName, rejectAbility.getLevel(), targetName);
                    changed = true;
                }
            } else if (type == ActionType.REMOVE_ABILITY) {
                CharacterAbility removeAbility = data.getAbilities().stream()
                        .filter(a -> a.getId().equals(packet.abilityId))
                        .findFirst()
                        .orElse(null);
                if (removeAbility != null) {
                    if (removeAbility.getStatus() != net.wisienek.bellamod.data.AbilityStatus.REJECTED) {
                        data.setAvailableSkillPoints(data.getAvailableSkillPoints() + removeAbility.getCost());
                    }
                    AbilityTemplateManager templateManager = AbilityTemplateManager.getInstance();
                    AbilityTemplate template = templateManager.get(removeAbility.getTemplateId());
                    String abilityName = template != null ? template.getName() : removeAbility.getTemplateId();
                    int abilityLevel = removeAbility.getLevel();
                    data.removeAbility(packet.abilityId);
                    data.recalculateStats();
                    BellaMod.LOGGER.info("Admin {} removed ability {} (level {}) from player {}",
                            admin.getName().getString(), abilityName, abilityLevel, targetName);
                    changed = true;
                }
            } else if (type == ActionType.ADD_ABILITY_WITH_COST || type == ActionType.ADD_ABILITY_FREE) {
                net.wisienek.bellamod.data.AbilityTemplateManager manager = net.wisienek.bellamod.data.AbilityTemplateManager
                        .getInstance();
                net.wisienek.bellamod.data.AbilityTemplate template = manager.get(packet.templateId);
                if (template != null) {
                    int currentMaxLevel = data.getAbilities().stream()
                            .filter(a -> a.getTemplateId().equals(packet.templateId)
                                    && a.getStatus() == AbilityStatus.APPROVED)
                            .mapToInt(CharacterAbility::getLevel)
                            .max()
                            .orElse(0);

                    if (packet.level <= currentMaxLevel + 1) {
                        int cumulativeCost = 0;
                        for (int i = 1; i <= packet.level; i++) {
                            cumulativeCost += template.calculateCost(i);
                        }

                        int costToPay = cumulativeCost;
                        if (currentMaxLevel > 0) {
                            CharacterAbility existing = data.getAbilities().stream()
                                    .filter(a -> a.getTemplateId().equals(packet.templateId)
                                            && a.getStatus() == AbilityStatus.APPROVED)
                                    .findFirst()
                                    .orElse(null);
                            if (existing != null) {
                                costToPay = cumulativeCost - existing.getCost();
                            }
                        }

                        if (type == ActionType.ADD_ABILITY_WITH_COST && data.getAvailableSkillPoints() < costToPay) {
                            // insufficient points, do nothing
                        } else {
                            CharacterAbility newAbility = template.createAbility(packet.level);
                            if (type == ActionType.ADD_ABILITY_FREE) {
                                newAbility.setStatus(AbilityStatus.APPROVED);
                                newAbility.setCost(0);
                                BellaMod.LOGGER.info("Admin {} added ability {} (level {}) for free to player {}",
                                        admin.getName().getString(), template.getName(), packet.level, targetName);
                            } else {
                                newAbility.setCost(cumulativeCost);
                                newAbility.setStatus(AbilityStatus.PENDING);
                                data.setAvailableSkillPoints(data.getAvailableSkillPoints() - costToPay);
                                BellaMod.LOGGER.info("Admin {} added ability {} (level {}) with cost {} to player {}",
                                        admin.getName().getString(), template.getName(), packet.level, costToPay,
                                        targetName);
                            }
                            data.addAbility(newAbility);
                            data.recalculateStats();
                            changed = true;
                        }
                    }
                }
            }

            if (changed) {
                CharacterDataManager.getInstance().saveData(packet.targetPlayerUUID);
                NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(data, false));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
