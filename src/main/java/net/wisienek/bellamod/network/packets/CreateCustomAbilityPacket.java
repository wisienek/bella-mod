package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.AbilityType;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.SyncAbilityTemplatesPacket;
import net.wisienek.bellamod.util.PermissionHandler;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class CreateCustomAbilityPacket {

    private final UUID targetPlayerUUID;
    private final String id;
    private final String name;
    private final String description;
    private final AbilityType type;
    private final int strengthPerLevel;
    private final int agilityPerLevel;
    private final int intelligencePerLevel;
    private final int baseCost;
    private final int costPerLevel;
    private final int level;
    private final int abilityCost;
    private final List<String> whitelist;

    public CreateCustomAbilityPacket(UUID targetPlayerUUID, String id, String name, String description,
            AbilityType type, int strengthPerLevel, int agilityPerLevel, int intelligencePerLevel,
            int baseCost, int costPerLevel, int level, int abilityCost, List<String> whitelist) {
        this.targetPlayerUUID = targetPlayerUUID;
        this.id = id;
        this.name = name;
        this.description = description;
        this.type = type;
        this.strengthPerLevel = strengthPerLevel;
        this.agilityPerLevel = agilityPerLevel;
        this.intelligencePerLevel = intelligencePerLevel;
        this.baseCost = baseCost;
        this.costPerLevel = costPerLevel;
        this.level = level;
        this.abilityCost = abilityCost;
        this.whitelist = whitelist != null ? new ArrayList<>(whitelist) : new ArrayList<>();
    }

    public static void encode(CreateCustomAbilityPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.targetPlayerUUID);
        buf.writeUtf(packet.id);
        buf.writeUtf(packet.name);
        buf.writeUtf(packet.description);
        buf.writeUtf(packet.type.name());
        buf.writeInt(packet.strengthPerLevel);
        buf.writeInt(packet.agilityPerLevel);
        buf.writeInt(packet.intelligencePerLevel);
        buf.writeInt(packet.baseCost);
        buf.writeInt(packet.costPerLevel);
        buf.writeInt(packet.level);
        buf.writeInt(packet.abilityCost);
        buf.writeInt(packet.whitelist.size());
        for (String entry : packet.whitelist) {
            buf.writeUtf(entry);
        }
    }

    public static CreateCustomAbilityPacket decode(FriendlyByteBuf buf) {
        UUID targetUUID = buf.readUUID();
        String id = buf.readUtf();
        String name = buf.readUtf();
        String description = buf.readUtf();
        AbilityType type = AbilityType.valueOf(buf.readUtf());
        int strengthPerLevel = buf.readInt();
        int agilityPerLevel = buf.readInt();
        int intelligencePerLevel = buf.readInt();
        int baseCost = buf.readInt();
        int costPerLevel = buf.readInt();
        int level = buf.readInt();
        int abilityCost = buf.readInt();
        int whitelistSize = buf.readInt();
        List<String> whitelist = new ArrayList<>();
        for (int i = 0; i < whitelistSize; i++) {
            whitelist.add(buf.readUtf());
        }
        return new CreateCustomAbilityPacket(targetUUID, id, name, description, type,
                strengthPerLevel, agilityPerLevel, intelligencePerLevel,
                baseCost, costPerLevel, level, abilityCost, whitelist);
    }

    public static void handle(CreateCustomAbilityPacket packet, Supplier<NetworkEvent.Context> ctx) {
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

            AbilityTemplate template = new AbilityTemplate();
            template.setId(packet.id);
            template.setName(packet.name);
            template.setDescription(packet.description);
            template.setType(packet.type);
            template.setStrengthPerLevel(packet.strengthPerLevel);
            template.setAgilityPerLevel(packet.agilityPerLevel);
            template.setIntelligencePerLevel(packet.intelligencePerLevel);
            template.setBaseCost(packet.baseCost);
            template.setCostPerLevel(packet.costPerLevel);
            template.setCustom(true);

            List<UUID> whitelistUUIDs = new ArrayList<>();
            if (!packet.whitelist.isEmpty()) {
                for (String entry : packet.whitelist) {
                    try {
                        UUID uuid = UUID.fromString(entry);
                        whitelistUUIDs.add(uuid);
                    } catch (IllegalArgumentException e) {
                        MinecraftServer server = admin.getServer();
                        if (server != null) {
                            ServerPlayer player = server.getPlayerList().getPlayerByName(entry);
                            if (player != null) {
                                whitelistUUIDs.add(player.getUUID());
                            } else {
                                admin.sendSystemMessage(Component.translatable(
                                        "bellamod.admin.ability.create_custom.warning.player_not_found", entry));
                            }
                        }
                    }
                }
            }
            template.setWhitelist(whitelistUUIDs);

            AbilityTemplateManager.getInstance().add(template);

            CharacterAbility ability = template.createAbility(packet.level);
            ability.setStatus(net.wisienek.bellamod.data.AbilityStatus.APPROVED);
            ability.setCost(packet.abilityCost);

            data.addAbility(ability);
            data.recalculateStats();

            CharacterDataManager.getInstance().saveData(packet.targetPlayerUUID);
            NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(data, false));

            MinecraftServer server = admin.getServer();
            if (server != null) {
                Collection<AbilityTemplate> allTemplates = AbilityTemplateManager.getInstance().getAll();
                NetworkHandler.broadcastToAll(server,
                        new SyncAbilityTemplatesPacket(new ArrayList<>(allTemplates)));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
