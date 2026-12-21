package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityType;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.AbilityTemplateFileManager;
import net.wisienek.bellamod.util.PermissionHandler;
import net.wisienek.bellamod.util.TextSanitizer;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class UpdateCustomAbilityPacket {

    private final String templateId;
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

    public UpdateCustomAbilityPacket(String templateId, String name, String description, AbilityType type,
            int strengthPerLevel, int agilityPerLevel, int intelligencePerLevel, int baseCost, int costPerLevel,
            int maxLevel,
            int abilityCost,
            List<String> whitelist, boolean whitelistMode, int creationMaxLevel, int autoApproveUpTo, String access) {
        this.templateId = templateId;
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

    public static void encode(UpdateCustomAbilityPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.templateId);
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

    public static UpdateCustomAbilityPacket decode(FriendlyByteBuf buf) {
        String templateId = buf.readUtf();
        String name = buf.readUtf();
        String description = buf.readUtf();
        AbilityType type = AbilityType.valueOf(buf.readUtf());
        int str = buf.readInt();
        int agi = buf.readInt();
        int intl = buf.readInt();
        int base = buf.readInt();
        int perLevel = buf.readInt();
        int maxLevel = buf.readInt();
        int abilityCost = buf.readInt();
        boolean whitelistMode = buf.readBoolean();
        int size = buf.readInt();
        List<String> whitelist = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            whitelist.add(buf.readUtf());
        }
        int creationMaxLevel = buf.readInt();
        int autoApproveUpTo = buf.readInt();
        String access = buf.readUtf();
        return new UpdateCustomAbilityPacket(templateId, name, description, type, str, agi, intl, base, perLevel,
                maxLevel, abilityCost, whitelist, whitelistMode, creationMaxLevel, autoApproveUpTo, access);
    }

    public static void handle(UpdateCustomAbilityPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer admin = ctx.get().getSender();
            if (admin == null) {
                return;
            }
            if (!PermissionHandler.canEditAllProfiles(admin)) {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.no_permission"));
                return;
            }
            MinecraftServer server = admin.getServer();
            if (server == null) {
                return;
            }

            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            AbilityTemplate template = manager.get(packet.templateId);
            if (template == null) {
                admin.sendSystemMessage(Component.translatable(
                        "bellamod.admin.ability.create_custom.warning.player_not_found", packet.templateId));
                return;
            }

            net.wisienek.bellamod.data.AbilityAccess access = net.wisienek.bellamod.data.AbilityAccess
                    .fromJson(packet.access);
            java.util.List<java.util.UUID> parsedWhitelist = TextSanitizer.parseUuidList(packet.whitelist);
            if ((access == net.wisienek.bellamod.data.AbilityAccess.WHITELIST
                    || access == net.wisienek.bellamod.data.AbilityAccess.BLACKLIST)
                    && parsedWhitelist.isEmpty()) {
                admin.sendSystemMessage(Component
                        .translatable("bellamod.admin.ability.create_custom.error.list_required"));
                return;
            }

            // Preserve all formatting codes in name/description (normalize & to §)
            template.setName(TextSanitizer.colorizeLegacy(packet.name));
            template.setDescription(TextSanitizer.colorizeLegacy(packet.description));
            template.setType(packet.type);
            template.setStrengthPerLevel(packet.strengthPerLevel);
            template.setAgilityPerLevel(packet.agilityPerLevel);
            template.setIntelligencePerLevel(packet.intelligencePerLevel);
            template.setBaseCost(packet.baseCost);
            template.setCostPerLevel(packet.costPerLevel);
            template.setMaxLevel(packet.maxLevel);
            template.setCreationMaxLevel(packet.creationMaxLevel);
            template.setAutoApproveUpTo(packet.autoApproveUpTo);
            template.setAccess(access);
            template.setWhitelist(parsedWhitelist);
            template.setWhitelistMode(packet.whitelistMode);
            if (access == net.wisienek.bellamod.data.AbilityAccess.WHITELIST) {
                template.setWhitelistMode(true);
            } else if (access == net.wisienek.bellamod.data.AbilityAccess.BLACKLIST) {
                template.setWhitelistMode(false);
            }
            manager.add(template);
            AbilityTemplateFileManager.saveTemplate(server, template);

            // Update players
            CharacterDataManager dataManager = CharacterDataManager.getInstance();
            File[] files = new File(server.getServerDirectory(), "bellamod_characters")
                    .listFiles((dir, name) -> name.endsWith(".dat"));
            if (files != null) {
                for (File f : files) {
                    try {
                        UUID uuid = UUID.fromString(f.getName().substring(0, f.getName().length() - 4));
                        PlayerCharacterData data = dataManager.getOrCreateData(uuid);
                        boolean touched = false;
                        for (CharacterAbility ability : data.getAbilities()) {
                            if (packet.templateId.equals(ability.getTemplateId())) {
                                int lvl = ability.getLevel();
                                if (lvl > packet.maxLevel) {
                                    ability.setLevel(packet.maxLevel);
                                    lvl = packet.maxLevel;
                                }
                                ability.setCustomName(template.getName());
                                ability.setCustomDescription(template.getDescription());
                                ability.setType(template.getType());
                                ability.setStrengthModifier(template.calculateStrength(lvl));
                                ability.setAgilityModifier(template.calculateAgility(lvl));
                                ability.setIntelligenceModifier(template.calculateIntelligence(lvl));
                                ability.setCost(template.calculateCost(lvl));
                                touched = true;
                            }
                        }
                        if (touched) {
                            data.recalculateStats();
                            dataManager.saveData(uuid);
                            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                            if (sp != null) {
                                NetworkHandler.sendToClient(sp, new SyncCharacterDataPacket(data, false));
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            }

            Collection<AbilityTemplate> allTemplates = AbilityTemplateManager.getInstance().getAll();
            NetworkHandler.broadcastToAll(server, new SyncAbilityTemplatesPacket(new ArrayList<>(allTemplates)));

            BellaMod.LOGGER.info("Admin {} edited custom ability: {} (ID: {})",
                    admin.getName().getString(), template.getName(), packet.templateId);
        });
        ctx.get().setPacketHandled(true);
    }
}
