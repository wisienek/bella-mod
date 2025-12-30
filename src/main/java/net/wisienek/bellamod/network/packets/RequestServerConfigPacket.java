package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.function.Supplier;

public class RequestServerConfigPacket {

    public RequestServerConfigPacket() {
    }

    public static void encode(RequestServerConfigPacket packet, FriendlyByteBuf buf) {
    }

    public static RequestServerConfigPacket decode(FriendlyByteBuf buf) {
        return new RequestServerConfigPacket();
    }

    public static void handle(RequestServerConfigPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;
            if (!PermissionHandler.canEditAllProfiles(player))
                return;

            int initialSkillPoints = ServerConfig.getInitialSkillPoints();
            NetworkHandler.sendToClient(player, new SyncServerConfigPacket(initialSkillPoints));
        });
        ctx.get().setPacketHandled(true);
    }
}
