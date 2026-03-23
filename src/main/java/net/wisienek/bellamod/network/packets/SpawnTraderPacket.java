package net.wisienek.bellamod.network.packets;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.MenuProvider;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import net.wisienek.bellamod.entity.ModEntities;
import net.wisienek.bellamod.entity.TraderEntity;
import net.wisienek.bellamod.menu.TraderEditMenu;
import net.wisienek.bellamod.trader.TraderOfferManager;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.Collections;
import java.util.UUID;
import java.util.function.Supplier;

public class SpawnTraderPacket {

    private final BlockPos pos;

    public SpawnTraderPacket(BlockPos pos) {
        this.pos = pos;
    }

    public static void encode(SpawnTraderPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos);
    }

    public static SpawnTraderPacket decode(FriendlyByteBuf buf) {
        return new SpawnTraderPacket(buf.readBlockPos());
    }

    public static void handle(SpawnTraderPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PermissionHandler.isAdmin(player))
                return;

            ServerLevel level = player.serverLevel();
            TraderEntity trader = ModEntities.TRADER.get().create(level);
            if (trader == null)
                return;

            String traderId = "trader_" + UUID.randomUUID().toString().substring(0, 8);
            trader.setTraderId(traderId);
            trader.setPos(packet.pos.getX() + 0.5, packet.pos.getY() + 1.0, packet.pos.getZ() + 0.5);
            level.addFreshEntity(trader);

            TraderOfferManager.getInstance().setOffers(traderId, Collections.emptyList());

            NetworkHooks.openScreen(player, new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return Component.translatable("bellamod.trader.edit.title");
                }

                @Override
                public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
                    return new TraderEditMenu(id, inv, traderId, "", Collections.emptyList(),
                            new SimpleContainer(TraderEditMenu.TEMPLATE_SLOTS));
                }
            }, buf -> TraderEditMenu.writeToBuffer(buf, traderId, "", Collections.emptyList()));
        });
        ctx.get().setPacketHandled(true);
    }
}
