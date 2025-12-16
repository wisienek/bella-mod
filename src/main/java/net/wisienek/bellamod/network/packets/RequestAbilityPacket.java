package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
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

            int cost = template.calculateCost(packet.level);
            if (data.getAvailableSkillPoints() < cost) {
                return;
            }

            if (packet.isLevelUp) {
                // Level up existing ability
                CharacterAbility existing = data.getAbilities().stream()
                        .filter(a -> {
                            try {
                                String id = (String) a.getClass().getMethod("getTemplateId").invoke(a);
                                return packet.templateId.equals(id);
                            } catch (Exception e) {
                                return false;
                            }
                        })
                        .findFirst()
                        .orElse(null);

                if (existing != null) {
                    try {
                        int currentLevel = (int) existing.getClass().getMethod("getLevel").invoke(existing);
                        if (currentLevel >= packet.level || packet.level > 5) {
                            // Invalid level
                            return;
                        }
                        existing.getClass().getMethod("setLevel", int.class).invoke(existing, packet.level);
                        existing.getClass().getMethod("setCost", int.class).invoke(existing, cost);
                        existing.getClass().getMethod("setStrengthModifier", int.class)
                                .invoke(existing, template.calculateStrength(packet.level));
                        existing.getClass().getMethod("setAgilityModifier", int.class)
                                .invoke(existing, template.calculateAgility(packet.level));
                        existing.getClass().getMethod("setIntelligenceModifier", int.class)
                                .invoke(existing, template.calculateIntelligence(packet.level));
                        existing.getClass().getMethod("setStatus",
                                net.wisienek.bellamod.data.AbilityStatus.class)
                                .invoke(existing, net.wisienek.bellamod.data.AbilityStatus.PENDING);
                    } catch (Exception e) {
                        net.wisienek.bellamod.BellaMod.LOGGER.error("Error leveling up ability", e);
                        return;
                    }
                } else {
                    // Ability not found
                    return;
                }
            } else {
                // Create new ability
                CharacterAbility ability = template.createAbility(packet.level);
                try {
                    ability.getClass().getMethod("setStatus", net.wisienek.bellamod.data.AbilityStatus.class)
                            .invoke(ability, net.wisienek.bellamod.data.AbilityStatus.PENDING);
                } catch (Exception e) {
                    net.wisienek.bellamod.BellaMod.LOGGER.error("Error setting ability status", e);
                }
                data.addAbility(ability);
            }

            try {
                data.getClass().getMethod("recalculateStats").invoke(data);
            } catch (Exception e) {
                net.wisienek.bellamod.BellaMod.LOGGER.error("Error recalculating stats", e);
            }
            CharacterDataManager.getInstance().saveData(player.getUUID());
            NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
        });
        ctx.get().setPacketHandled(true);
    }
}
