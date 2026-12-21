package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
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

import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class AdminActionPacket {

    public enum ActionType {
        ADD_PU, REMOVE_PU, APPROVE_ABILITY, REJECT_ABILITY, REMOVE_ABILITY,
        ADD_ABILITY_WITH_COST, ADD_ABILITY_FREE, LEVEL_UP_ABILITY, LEVEL_DOWN_ABILITY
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

    public AdminActionPacket(UUID targetPlayerUUID, String templateId, int level, boolean free) {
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
            return new AdminActionPacket(targetUUID, templateId, level,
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
                admin.sendSystemMessage(Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            PlayerCharacterData data = CharacterDataManager.getInstance().getData(packet.targetPlayerUUID);
            if (data == null) {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.player_not_found"));
                return;
            }

            ActionHandler handler = HANDLERS.get(packet.actionType);
            if (handler == null)
                return;

            boolean changed = handler
                    .execute(new ActionContext(packet, data, admin, resolveTargetName(admin, packet.targetPlayerUUID)));
            if (changed) {
                CharacterDataManager.getInstance().saveData(packet.targetPlayerUUID);
                NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(data, false));
                if (packet.actionType == ActionType.APPROVE_ABILITY || packet.actionType == ActionType.REJECT_ABILITY) {
                    SyncPendingAbilitiesPacket.sendTo(admin);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private static final Map<ActionType, ActionHandler> HANDLERS = Map.ofEntries(
            Map.entry(ActionType.ADD_PU, new AddPuHandler()),
            Map.entry(ActionType.REMOVE_PU, new RemovePuHandler()),
            Map.entry(ActionType.APPROVE_ABILITY, new ApproveAbilityHandler()),
            Map.entry(ActionType.REJECT_ABILITY, new RejectAbilityHandler()),
            Map.entry(ActionType.REMOVE_ABILITY, new RemoveAbilityHandler()),
            Map.entry(ActionType.LEVEL_UP_ABILITY, new LevelUpAbilityHandler()),
            Map.entry(ActionType.LEVEL_DOWN_ABILITY, new LevelDownAbilityHandler()),
            Map.entry(ActionType.ADD_ABILITY_WITH_COST, new AddAbilityHandler(false)),
            Map.entry(ActionType.ADD_ABILITY_FREE, new AddAbilityHandler(true)));

    private record ActionContext(
            AdminActionPacket packet,
            PlayerCharacterData data,
            ServerPlayer admin,
            String targetName) {
    }

    private interface ActionHandler {
        /** @return true if state changed and should be persisted */
        boolean execute(ActionContext ctx);
    }

    private static String resolveTargetName(ServerPlayer admin, UUID targetUUID) {
        MinecraftServer server = admin.getServer();
        if (server != null) {
            ServerPlayer target = server.getPlayerList().getPlayer(targetUUID);
            if (target != null)
                return target.getName().getString();
        }
        return targetUUID.toString();
    }

    private static CharacterAbility findAbility(PlayerCharacterData data, UUID abilityId) {
        return data.getAbilities().stream()
                .filter(a -> a.getId().equals(abilityId))
                .findFirst().orElse(null);
    }

    private static String abilityName(CharacterAbility ability) {
        AbilityTemplate template = AbilityTemplateManager.getInstance().get(ability.getTemplateId());
        return template != null ? template.getName() : ability.getTemplateId();
    }

    private static void applyStats(CharacterAbility ability, AbilityTemplate template, int level) {
        if (template == null)
            return;
        ability.setStrengthModifier(template.calculateStrength(level));
        ability.setAgilityModifier(template.calculateAgility(level));
        ability.setIntelligenceModifier(template.calculateIntelligence(level));
    }

    private static class AddPuHandler implements ActionHandler {
        @Override
        public boolean execute(ActionContext ctx) {
            ctx.data().setAvailableSkillPoints(ctx.data().getAvailableSkillPoints() + ctx.packet().amount);
            BellaMod.LOGGER.info("Admin {} added {} PU to player {}",
                    ctx.admin().getName().getString(), ctx.packet().amount, ctx.targetName());
            return true;
        }
    }

    private static class RemovePuHandler implements ActionHandler {
        @Override
        public boolean execute(ActionContext ctx) {
            ctx.data().setAvailableSkillPoints(Math.max(0, ctx.data().getAvailableSkillPoints() - ctx.packet().amount));
            BellaMod.LOGGER.info("Admin {} removed {} PU from player {}",
                    ctx.admin().getName().getString(), ctx.packet().amount, ctx.targetName());
            return true;
        }
    }

    private static class ApproveAbilityHandler implements ActionHandler {
        @Override
        public boolean execute(ActionContext ctx) {
            CharacterAbility ability = findAbility(ctx.data(), ctx.packet().abilityId);
            if (ability == null || ability.getStatus() != AbilityStatus.PENDING)
                return false;

            ability.setStatus(AbilityStatus.APPROVED);
            ctx.data().recalculateStats();
            BellaMod.LOGGER.info("Admin {} approved ability {} (level {}) for player {}",
                    ctx.admin().getName().getString(), abilityName(ability), ability.getLevel(), ctx.targetName());
            return true;
        }
    }

    private static class RejectAbilityHandler implements ActionHandler {
        @Override
        public boolean execute(ActionContext ctx) {
            CharacterAbility ability = findAbility(ctx.data(), ctx.packet().abilityId);
            if (ability == null || ability.getStatus() != AbilityStatus.PENDING)
                return false;

            ctx.data().setAvailableSkillPoints(ctx.data().getAvailableSkillPoints() + ability.getCost());
            ability.setStatus(AbilityStatus.REJECTED);
            if (ability.getTemplateId() != null && !ability.getTemplateId().isEmpty()) {
                ctx.data().clearApplicationCooldown(ability.getTemplateId());
            }
            ctx.data().recalculateStats();
            BellaMod.LOGGER.info("Admin {} rejected ability {} (level {}) for player {}",
                    ctx.admin().getName().getString(), abilityName(ability), ability.getLevel(), ctx.targetName());
            return true;
        }
    }

    private static class RemoveAbilityHandler implements ActionHandler {
        @Override
        public boolean execute(ActionContext ctx) {
            CharacterAbility ability = findAbility(ctx.data(), ctx.packet().abilityId);
            if (ability == null)
                return false;

            if (ability.getStatus() != AbilityStatus.REJECTED) {
                ctx.data().setAvailableSkillPoints(ctx.data().getAvailableSkillPoints() + ability.getCost());
            }
            int level = ability.getLevel();
            String name = abilityName(ability);
            ctx.data().removeAbility(ctx.packet().abilityId);
            ctx.data().recalculateStats();
            BellaMod.LOGGER.info("Admin {} removed ability {} (level {}) from player {}",
                    ctx.admin().getName().getString(), name, level, ctx.targetName());
            return true;
        }
    }

    private static class LevelUpAbilityHandler implements ActionHandler {
        @Override
        public boolean execute(ActionContext ctx) {
            CharacterAbility ability = findAbility(ctx.data(), ctx.packet().abilityId);
            if (ability == null)
                return false;

            AbilityTemplate template = AbilityTemplateManager.getInstance().get(ability.getTemplateId());
            int maxLevel = template != null ? template.getMaxLevel() : 5;
            if (ability.getLevel() >= maxLevel)
                return false;
            int newLevel = ability.getLevel() + 1;
            ability.setLevel(newLevel);
            ability.setCost(ability.getCost() + (template != null ? template.calculateCost(newLevel) : 0));
            applyStats(ability, template, newLevel);
            ctx.data().recalculateStats();
            BellaMod.LOGGER.info("Admin {} leveled up ability {} to level {} for player {}",
                    ctx.admin().getName().getString(), abilityName(ability), newLevel, ctx.targetName());
            return true;
        }
    }

    private static class LevelDownAbilityHandler implements ActionHandler {
        @Override
        public boolean execute(ActionContext ctx) {
            CharacterAbility ability = findAbility(ctx.data(), ctx.packet().abilityId);
            if (ability == null)
                return false;

            AbilityTemplate template = AbilityTemplateManager.getInstance().get(ability.getTemplateId());
            int currentLevel = ability.getLevel();

            if (currentLevel > 1) {
                int newLevel = currentLevel - 1;
                int removedCost = template != null ? template.calculateCost(currentLevel) : 0;
                ability.setLevel(newLevel);
                ability.setCost(Math.max(0, ability.getCost() - removedCost));
                if (ability.getStatus() != AbilityStatus.REJECTED) {
                    ctx.data().setAvailableSkillPoints(ctx.data().getAvailableSkillPoints() + removedCost);
                }
                applyStats(ability, template, newLevel);
                ctx.data().recalculateStats();
                BellaMod.LOGGER.info("Admin {} leveled down ability {} to level {} for player {}",
                        ctx.admin().getName().getString(), abilityName(ability), newLevel, ctx.targetName());
            } else {
                if (ability.getStatus() != AbilityStatus.REJECTED) {
                    ctx.data().setAvailableSkillPoints(ctx.data().getAvailableSkillPoints() + ability.getCost());
                }
                String name = abilityName(ability);
                ctx.data().removeAbility(ctx.packet().abilityId);
                ctx.data().recalculateStats();
                BellaMod.LOGGER.info("Admin {} removed ability {} (level 1 -> 0) from player {}",
                        ctx.admin().getName().getString(), name, ctx.targetName());
            }
            return true;
        }
    }

    private static class AddAbilityHandler implements ActionHandler {
        private final boolean free;

        AddAbilityHandler(boolean free) {
            this.free = free;
        }

        @Override
        public boolean execute(ActionContext ctx) {
            AbilityTemplate template = AbilityTemplateManager.getInstance().get(ctx.packet().templateId);
            if (template == null)
                return false;

            int currentMaxLevel = ctx.data().getAbilities().stream()
                    .filter(a -> a.getTemplateId().equals(ctx.packet().templateId)
                            && a.getStatus() == AbilityStatus.APPROVED)
                    .mapToInt(CharacterAbility::getLevel)
                    .max().orElse(0);

            if (ctx.packet().level > currentMaxLevel + 1)
                return false;

            int cumulativeCost = 0;
            for (int i = 1; i <= ctx.packet().level; i++)
                cumulativeCost += template.calculateCost(i);

            int costToPay = cumulativeCost;
            if (currentMaxLevel > 0) {
                CharacterAbility existing = ctx.data().getAbilities().stream()
                        .filter(a -> a.getTemplateId().equals(ctx.packet().templateId)
                                && a.getStatus() == AbilityStatus.APPROVED)
                        .findFirst().orElse(null);
                if (existing != null)
                    costToPay = cumulativeCost - existing.getCost();
            }

            if (!free && ctx.data().getAvailableSkillPoints() < costToPay)
                return false;

            CharacterAbility newAbility = template.createAbility(ctx.packet().level);
            if (free) {
                newAbility.setStatus(AbilityStatus.APPROVED);
                newAbility.setCost(0);
                BellaMod.LOGGER.info("Admin {} added ability {} (level {}) for free to player {}",
                        ctx.admin().getName().getString(), template.getName(), ctx.packet().level, ctx.targetName());
            } else {
                newAbility.setCost(cumulativeCost);
                newAbility.setStatus(AbilityStatus.PENDING);
                ctx.data().setAvailableSkillPoints(ctx.data().getAvailableSkillPoints() - costToPay);
                BellaMod.LOGGER.info("Admin {} added ability {} (level {}) with cost {} to player {}",
                        ctx.admin().getName().getString(), template.getName(), ctx.packet().level, costToPay,
                        ctx.targetName());
            }
            ctx.data().addAbility(newAbility);
            ctx.data().recalculateStats();
            return true;
        }
    }
}
