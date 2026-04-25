package net.wisienek.bellamod.network.packets;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.entity.ModEntities;
import net.wisienek.bellamod.entity.TraderEntity;
import net.wisienek.bellamod.trader.TraderOffer;
import net.wisienek.bellamod.trader.TraderOfferManager;
import net.wisienek.bellamod.trader.TraderShardUtil;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class PlaceTraderFromShardPacket {

    private final BlockPos pos;

    public PlaceTraderFromShardPacket(BlockPos pos) {
        this.pos = pos;
    }

    public static void encode(PlaceTraderFromShardPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos);
    }

    public static PlaceTraderFromShardPacket decode(FriendlyByteBuf buf) {
        return new PlaceTraderFromShardPacket(buf.readBlockPos());
    }

    public static void handle(PlaceTraderFromShardPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PermissionHandler.isAdmin(player))
                return;

            ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
            if (!TraderShardUtil.isTraderShard(held))
                return;

            CompoundTag shardData = TraderShardUtil.getShardData(held);
            if (shardData == null)
                return;

            String mode = shardData.getString(TraderShardUtil.KEY_MODE);
            String sourceId = shardData.getString(TraderShardUtil.KEY_TRADER_ID);
            String nameRaw = shardData.getString(TraderShardUtil.KEY_NAME_RAW);
            List<TraderOffer> offers = TraderShardUtil.readOffers(shardData);

            String traderId = TraderShardUtil.MODE_STORE.equals(mode)
                    ? sourceId
                    : "trader_" + UUID.randomUUID().toString().substring(0, 8);

            ServerLevel level = player.serverLevel();
            TraderEntity trader = ModEntities.TRADER.get().create(level);
            if (trader == null)
                return;

            trader.setTraderId(traderId);
            trader.setCustomNameFromRaw(nameRaw);
            trader.setPos(packet.pos.getX() + 0.5, packet.pos.getY() + 1.0, packet.pos.getZ() + 0.5);
            level.addFreshEntity(trader);

            TraderOfferManager.getInstance().setOffers(traderId, offers);

            held.shrink(1);
        });
        ctx.get().setPacketHandled(true);
    }
}
