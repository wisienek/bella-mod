package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.AbilityAccess;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.AbilityType;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;
import net.wisienek.bellamod.util.TextSanitizer;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class SyncAbilityTemplatesPacket {

    private final List<AbilityTemplate> templates;

    public SyncAbilityTemplatesPacket(List<AbilityTemplate> templates) {
        this.templates = templates;
    }

    public static void sendTo(ServerPlayer player) {
        NetworkHandler.sendToClient(player, new SyncAbilityTemplatesPacket(templatesFor(player)));
    }

    public static void broadcast(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendTo(player);
        }
    }

    public static void encode(SyncAbilityTemplatesPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.templates.size());
        for (AbilityTemplate template : packet.templates) {
            buf.writeUtf(template.getId() != null ? template.getId() : "");
            buf.writeUtf(template.getName() != null ? template.getName() : "");
            buf.writeUtf(template.getDescription() != null ? template.getDescription() : "");
            buf.writeUtf(template.getType() != null ? template.getType().name() : "OFFENSIVE");
            buf.writeInt(template.getStrengthPerLevel());
            buf.writeInt(template.getAgilityPerLevel());
            buf.writeInt(template.getIntelligencePerLevel());
            buf.writeInt(template.getBaseCost());
            buf.writeInt(template.getCostPerLevel());
            buf.writeBoolean(template.isCustom());
            buf.writeInt(template.getMaxLevel());
            buf.writeInt(template.getCreationMaxLevel());
            buf.writeInt(template.getAutoApproveUpTo());
            buf.writeUtf(template.getAccess().toJson());
            buf.writeBoolean(template.isWhitelistMode());
            List<String> whitelist = template.getWhitelist().stream().map(UUID::toString).toList();
            buf.writeInt(whitelist.size());
            for (String uuid : whitelist) {
                buf.writeUtf(uuid);
            }
        }
    }

    public static SyncAbilityTemplatesPacket decode(FriendlyByteBuf buf) {
        int count = buf.readInt();
        List<AbilityTemplate> templates = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String id = buf.readUtf();
            String name = buf.readUtf();
            String description = buf.readUtf();
            String typeStr = buf.readUtf();
            AbilityType type = AbilityType.fromJson(typeStr);
            int strengthPerLevel = buf.readInt();
            int agilityPerLevel = buf.readInt();
            int intelligencePerLevel = buf.readInt();
            int baseCost = buf.readInt();
            int costPerLevel = buf.readInt();
            boolean isCustom = buf.readBoolean();
            int maxLevel = buf.readInt();
            int creationMaxLevel = buf.readInt();
            int autoApproveUpTo = buf.readInt();
            AbilityAccess access = AbilityAccess.fromJson(buf.readUtf());
            boolean whitelistMode = buf.readBoolean();
            int whitelistSize = buf.readInt();
            List<String> whitelist = new ArrayList<>();
            for (int w = 0; w < whitelistSize; w++) {
                whitelist.add(buf.readUtf());
            }

            AbilityTemplate template = new AbilityTemplate();
            template.setId(id);
            template.setName(name);
            template.setDescription(description);
            template.setType(type);
            template.setStrengthPerLevel(strengthPerLevel);
            template.setAgilityPerLevel(agilityPerLevel);
            template.setIntelligencePerLevel(intelligencePerLevel);
            template.setBaseCost(baseCost);
            template.setCostPerLevel(costPerLevel);
            template.setCustom(isCustom);
            template.setMaxLevel(maxLevel);
            template.setCreationMaxLevel(creationMaxLevel);
            template.setAutoApproveUpTo(autoApproveUpTo);
            template.setAccess(access);
            template.setWhitelistMode(whitelistMode);
            template.setWhitelist(TextSanitizer.parseUuidList(whitelist));
            templates.add(template);
        }
        return new SyncAbilityTemplatesPacket(templates);
    }

    public static void handle(SyncAbilityTemplatesPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            manager.clear();
            for (AbilityTemplate template : packet.templates) {
                manager.add(template);
            }
            BellaMod.LOGGER.info("Synced {} ability templates to client", packet.templates.size());
        }));
        ctx.get().setPacketHandled(true);
    }

    private static List<AbilityTemplate> templatesFor(ServerPlayer player) {
        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        if (PermissionHandler.canOpenAdminPanel(player)) {
            return new ArrayList<>(manager.getAll());
        }
        List<AbilityTemplate> visible = new ArrayList<>();
        for (AbilityTemplate template : manager.getAllForPlayer(player.getUUID())) {
            AbilityTemplate copy = template.copy();
            copy.setWhitelist(redactWhitelist(template, player.getUUID()));
            visible.add(copy);
        }
        return visible;
    }

    private static List<UUID> redactWhitelist(AbilityTemplate template, UUID viewer) {
        List<UUID> source = template.getWhitelist();
        if (source.isEmpty()) {
            return List.of();
        }
        List<UUID> redacted = new ArrayList<>(source.size());
        if (source.contains(viewer)) {
            redacted.add(viewer);
        }
        int index = 0;
        while (redacted.size() < source.size()) {
            UUID placeholder = UUID.nameUUIDFromBytes(
                    ("hidden:" + template.getId() + ":" + index).getBytes(StandardCharsets.UTF_8));
            index++;
            if (!placeholder.equals(viewer) && !redacted.contains(placeholder)) {
                redacted.add(placeholder);
            }
        }
        return redacted;
    }
}
