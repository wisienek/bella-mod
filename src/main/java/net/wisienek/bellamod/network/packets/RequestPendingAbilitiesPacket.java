package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.function.Supplier;

public class RequestPendingAbilitiesPacket {

    public RequestPendingAbilitiesPacket() {
    }

    public static void encode(RequestPendingAbilitiesPacket packet, FriendlyByteBuf buf) {
    }

    public static RequestPendingAbilitiesPacket decode(FriendlyByteBuf buf) {
        return new RequestPendingAbilitiesPacket();
    }

    public static void handle(RequestPendingAbilitiesPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer admin = ctx.get().getSender();
            if (admin == null)
                return;

            if (!PermissionHandler.canEditAllProfiles(admin)) {
                admin.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            SyncPendingAbilitiesPacket.sendTo(admin);
        });
        ctx.get().setPacketHandled(true);
    }
}
