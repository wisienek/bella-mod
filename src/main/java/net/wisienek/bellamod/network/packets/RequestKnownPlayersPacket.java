package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class RequestKnownPlayersPacket {

    public RequestKnownPlayersPacket() {
    }

    public static void encode(RequestKnownPlayersPacket packet, FriendlyByteBuf buf) {
    }

    public static RequestKnownPlayersPacket decode(FriendlyByteBuf buf) {
        return new RequestKnownPlayersPacket();
    }

    public static void handle(RequestKnownPlayersPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) {
                return;
            }
            MinecraftServer server = sender.getServer();
            if (server == null) {
                return;
            }
            SyncKnownPlayersPacket.sendTo(sender, server);
        });
        ctx.get().setPacketHandled(true);
    }
}
