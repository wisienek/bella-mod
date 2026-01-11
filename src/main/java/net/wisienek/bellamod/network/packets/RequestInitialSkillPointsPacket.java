package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.network.NetworkHandler;

import java.util.function.Supplier;

public class RequestInitialSkillPointsPacket {

    public RequestInitialSkillPointsPacket() {
    }

    public static void encode(RequestInitialSkillPointsPacket packet, FriendlyByteBuf buf) {
    }

    public static RequestInitialSkillPointsPacket decode(FriendlyByteBuf buf) {
        return new RequestInitialSkillPointsPacket();
    }

    public static void handle(RequestInitialSkillPointsPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;

            int initialSkillPoints = ServerConfig.getInitialSkillPoints();
            NetworkHandler.sendToClient(player, new SyncInitialSkillPointsPacket(initialSkillPoints));
        });
        ctx.get().setPacketHandled(true);
    }
}
