package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.entity.TraderEntity;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.function.Supplier;

public class UpdateTraderNamePacket {

    private final String traderId;
    private final String nameRaw;

    public UpdateTraderNamePacket(String traderId, String nameRaw) {
        this.traderId = traderId;
        this.nameRaw = nameRaw == null ? "" : nameRaw;
    }

    public static void encode(UpdateTraderNamePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.traderId);
        buf.writeUtf(packet.nameRaw);
    }

    public static UpdateTraderNamePacket decode(FriendlyByteBuf buf) {
        return new UpdateTraderNamePacket(buf.readUtf(), buf.readUtf());
    }

    public static void handle(UpdateTraderNamePacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PermissionHandler.isAdmin(player))
                return;

            ServerLevel level = player.serverLevel();
            for (TraderEntity entity : level.getEntitiesOfClass(TraderEntity.class,
                    player.getBoundingBox().inflate(128))) {
                if (entity.getTraderId().equals(packet.traderId)) {
                    entity.setCustomNameFromRaw(packet.nameRaw.isEmpty() ? null : packet.nameRaw);
                    break;
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
