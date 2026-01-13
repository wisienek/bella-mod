package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.AbilityTemplateFileManager;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Supplier;

public class DeleteAbilityPacket {

    private final String templateId;

    public DeleteAbilityPacket(String templateId) {
        this.templateId = templateId;
    }

    public static void encode(DeleteAbilityPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.templateId);
    }

    public static DeleteAbilityPacket decode(FriendlyByteBuf buf) {
        return new DeleteAbilityPacket(buf.readUtf());
    }

    public static void handle(DeleteAbilityPacket packet, Supplier<NetworkEvent.Context> ctx) {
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

            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            if (!manager.has(packet.templateId)) {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.ability.delete.not_found", packet.templateId));
                return;
            }

            boolean deleted = AbilityTemplateFileManager.deleteTemplate(server, packet.templateId);
            if (deleted) {
                manager.remove(packet.templateId);
                Collection<net.wisienek.bellamod.data.AbilityTemplate> allTemplates = AbilityTemplateManager.getInstance().getAll();
                NetworkHandler.broadcastToAll(server, new SyncAbilityTemplatesPacket(new ArrayList<>(allTemplates)));
                admin.sendSystemMessage(Component.translatable("bellamod.admin.ability.deleted", packet.templateId));
                BellaMod.LOGGER.info("Admin {} deleted ability: {}", admin.getName().getString(), packet.templateId);
            } else {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.ability.delete.failed", packet.templateId));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
