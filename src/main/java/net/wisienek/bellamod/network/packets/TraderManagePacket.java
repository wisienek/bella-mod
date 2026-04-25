package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.entity.TraderEntity;
import net.wisienek.bellamod.trader.TraderOffer;
import net.wisienek.bellamod.trader.TraderOfferManager;
import net.wisienek.bellamod.trader.TraderShardUtil;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.List;
import java.util.function.Supplier;

public class TraderManagePacket {

    public enum Action {
        DELETE, STORE, COPY
    }

    private final String traderId;
    private final Action action;

    public TraderManagePacket(String traderId, Action action) {
        this.traderId = traderId;
        this.action = action;
    }

    public static void encode(TraderManagePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.traderId);
        buf.writeEnum(packet.action);
    }

    public static TraderManagePacket decode(FriendlyByteBuf buf) {
        return new TraderManagePacket(buf.readUtf(), buf.readEnum(Action.class));
    }

    public static void handle(TraderManagePacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PermissionHandler.isAdmin(player))
                return;

            ServerLevel level = player.serverLevel();
            TraderEntity target = findTrader(level, player, packet.traderId);
            if (target == null)
                return;

            switch (packet.action) {
                case DELETE -> handleDelete(target, packet.traderId);
                case STORE -> handleStore(player, target, packet.traderId);
                case COPY -> handleCopy(player, target, packet.traderId);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private static TraderEntity findTrader(ServerLevel level, ServerPlayer player, String traderId) {
        for (TraderEntity e : level.getEntitiesOfClass(TraderEntity.class,
                player.getBoundingBox().inflate(256))) {
            if (e.getTraderId().equals(traderId))
                return e;
        }
        return null;
    }

    private static void handleDelete(TraderEntity trader, String traderId) {
        trader.discard();
        TraderOfferManager.getInstance().deleteOffers(traderId);
    }

    private static void handleStore(ServerPlayer player, TraderEntity trader, String traderId) {
        List<TraderOffer> offers = TraderOfferManager.getInstance().getOffers(traderId);
        ItemStack shard = TraderShardUtil.createShard(traderId, trader.getCustomNameRaw(), offers,
                TraderShardUtil.MODE_STORE);
        giveOrDrop(player, shard);
        trader.discard();
        TraderOfferManager.getInstance().deleteOffers(traderId);
    }

    private static void handleCopy(ServerPlayer player, TraderEntity trader, String traderId) {
        List<TraderOffer> offers = TraderOfferManager.getInstance().getOffers(traderId);
        ItemStack shard = TraderShardUtil.createShard(traderId, trader.getCustomNameRaw(), offers,
                TraderShardUtil.MODE_COPY);
        giveOrDrop(player, shard);
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack))
            player.drop(stack, false);
    }
}
