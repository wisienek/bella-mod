package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;
import net.wisienek.bellamod.util.RaceTemplateFileManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Supplier;

public class DeleteRacePacket {

    private final String templateId;

    public DeleteRacePacket(String templateId) {
        this.templateId = templateId;
    }

    public static void encode(DeleteRacePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.templateId);
    }

    public static DeleteRacePacket decode(FriendlyByteBuf buf) {
        return new DeleteRacePacket(buf.readUtf());
    }

    public static void handle(DeleteRacePacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer admin = ctx.get().getSender();
            if (admin == null)
                return;

            if (!PermissionHandler.canEditAllProfiles(admin)) {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            MinecraftServer server = admin.getServer();
            if (server == null) {
                return;
            }

            RaceTemplateManager manager = RaceTemplateManager.getInstance();
            if (!manager.has(packet.templateId)) {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.race.delete.not_found", packet.templateId));
                return;
            }

            boolean deleted = RaceTemplateFileManager.deleteTemplate(server, packet.templateId);
            if (deleted) {
                manager.remove(packet.templateId);
                Collection<net.wisienek.bellamod.data.RaceTemplate> allTemplates = RaceTemplateManager.getInstance().getAll();
                NetworkHandler.broadcastToAll(server, new SyncRaceTemplatesPacket(new ArrayList<>(allTemplates)));
                admin.sendSystemMessage(Component.translatable("bellamod.admin.race.deleted", packet.templateId));
                BellaMod.LOGGER.info("Admin {} deleted race: {}", admin.getName().getString(), packet.templateId);
            } else {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.race.delete.failed", packet.templateId));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
