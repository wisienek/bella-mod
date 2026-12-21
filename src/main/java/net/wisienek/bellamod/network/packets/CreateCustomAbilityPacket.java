package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.AbilityType;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.AbilityTemplateFileManager;
import net.wisienek.bellamod.util.PermissionHandler;
import net.wisienek.bellamod.util.TextSanitizer;

import java.nio.file.Files;
import java.nio.file.Path;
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
    private final int maxLevel;
    private final int abilityCost;
    private final List<String> whitelist;
    private final boolean whitelistMode;
    private final int creationMaxLevel;
    private final int autoApproveUpTo;
    private final String access;

    public CreateCustomAbilityPacket(UUID targetPlayerUUID, String id, String name, String description,
            AbilityType type, int strengthPerLevel, int agilityPerLevel, int intelligencePerLevel,
            int baseCost, int costPerLevel, int maxLevel, int abilityCost, List<String> whitelist,
            boolean whitelistMode, int creationMaxLevel, int autoApproveUpTo, String access) {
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
        this.maxLevel = maxLevel;
        this.abilityCost = abilityCost;
        this.whitelist = whitelist != null ? new ArrayList<>(whitelist) : new ArrayList<>();
        this.whitelistMode = whitelistMode;
        this.creationMaxLevel = creationMaxLevel;
        this.autoApproveUpTo = autoApproveUpTo;
        this.access = access != null ? access : "open";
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
        buf.writeInt(packet.maxLevel);
        buf.writeInt(packet.abilityCost);
        buf.writeBoolean(packet.whitelistMode);
        buf.writeInt(packet.whitelist.size());
        for (String entry : packet.whitelist) {
            buf.writeUtf(entry);
        }
        buf.writeInt(packet.creationMaxLevel);
        buf.writeInt(packet.autoApproveUpTo);
        buf.writeUtf(packet.access);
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
        int maxLevel = buf.readInt();
        int abilityCost = buf.readInt();
        boolean whitelistMode = buf.readBoolean();
        int whitelistSize = buf.readInt();
        List<String> whitelist = new ArrayList<>();
        for (int i = 0; i < whitelistSize; i++) {
            whitelist.add(buf.readUtf());
        }
        int creationMaxLevel = buf.readInt();
        int autoApproveUpTo = buf.readInt();
        String access = buf.readUtf();
        return new CreateCustomAbilityPacket(targetUUID, id, name, description, type,
                strengthPerLevel, agilityPerLevel, intelligencePerLevel,
                baseCost, costPerLevel, maxLevel, abilityCost, whitelist, whitelistMode,
                creationMaxLevel, autoApproveUpTo, access);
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

            MinecraftServer server = admin.getServer();
            if (server == null) {
                return;
            }

            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();

            // Preserve all formatting codes in name/description (normalize & to §)
            String colorizedName = TextSanitizer.colorizeLegacy(packet.name);
            String colorizedDescription = TextSanitizer.colorizeLegacy(packet.description);

            // Only sluggify for ID generation (strips formatting)
            String baseSlug = TextSanitizer.slugify(packet.name);
            if (baseSlug.isBlank()) {
                baseSlug = "custom-ability";
            }
            Path abilitiesDir = AbilityTemplateFileManager.getServerAbilitiesDir(server);
            String uniqueSlug = ensureUniqueSlug(baseSlug, manager, abilitiesDir);

            AbilityTemplate template = new AbilityTemplate();
            template.setId(uniqueSlug);
            template.setName(colorizedName);
            template.setDescription(colorizedDescription);
            template.setType(packet.type);
            template.setStrengthPerLevel(packet.strengthPerLevel);
            template.setAgilityPerLevel(packet.agilityPerLevel);
            template.setIntelligencePerLevel(packet.intelligencePerLevel);
            template.setBaseCost(packet.baseCost);
            template.setCostPerLevel(packet.costPerLevel);
            template.setCustom(true);
            template.setMaxLevel(packet.maxLevel);
            template.setCreationMaxLevel(packet.creationMaxLevel);
            template.setAutoApproveUpTo(packet.autoApproveUpTo);
            template.setAccess(net.wisienek.bellamod.data.AbilityAccess.fromJson(packet.access));
            template.setWhitelistMode(packet.whitelistMode);
            if (template.getAccess() == net.wisienek.bellamod.data.AbilityAccess.WHITELIST) {
                template.setWhitelistMode(true);
            } else if (template.getAccess() == net.wisienek.bellamod.data.AbilityAccess.BLACKLIST) {
                template.setWhitelistMode(false);
            }

            List<UUID> whitelistUUIDs = new ArrayList<>();
            if (!packet.whitelist.isEmpty()) {
                for (String entry : packet.whitelist) {
                    try {
                        UUID uuid = UUID.fromString(entry);
                        whitelistUUIDs.add(uuid);
                    } catch (IllegalArgumentException e) {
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
            if ((template.getAccess() == net.wisienek.bellamod.data.AbilityAccess.WHITELIST
                    || template.getAccess() == net.wisienek.bellamod.data.AbilityAccess.BLACKLIST)
                    && whitelistUUIDs.isEmpty()) {
                admin.sendSystemMessage(Component
                        .translatable("bellamod.admin.ability.create_custom.error.list_required"));
                return;
            }

            manager.add(template);

            AbilityTemplateFileManager.saveTemplate(server, template);

            Collection<AbilityTemplate> allTemplates = AbilityTemplateManager.getInstance().getAll();
            NetworkHandler.broadcastToAll(server,
                    new SyncAbilityTemplatesPacket(new ArrayList<>(allTemplates)));

            BellaMod.LOGGER.info("Admin {} created custom ability: {} (ID: {})",
                    admin.getName().getString(), colorizedName, uniqueSlug);
        });
        ctx.get().setPacketHandled(true);
    }

    private static String ensureUniqueSlug(String baseSlug, AbilityTemplateManager manager, Path abilitiesDir) {
        String candidate = baseSlug.isBlank() ? "custom-ability" : baseSlug;
        int suffix = 2;
        while (manager.has(candidate) || Files.exists(abilitiesDir.resolve(candidate + ".json"))) {
            candidate = baseSlug + "-" + suffix;
            suffix++;
        }
        return candidate;
    }
}
