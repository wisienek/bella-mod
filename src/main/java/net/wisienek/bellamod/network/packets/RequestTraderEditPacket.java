package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.MenuProvider;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import net.wisienek.bellamod.entity.TraderEntity;
import net.wisienek.bellamod.menu.TraderEditMenu;
import net.wisienek.bellamod.trader.TraderOffer;
import net.wisienek.bellamod.trader.TraderOfferManager;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.List;
import java.util.function.Supplier;

public class RequestTraderEditPacket {

    private final String traderId;

    public RequestTraderEditPacket(String traderId) {
        this.traderId = traderId;
    }

    public static void encode(RequestTraderEditPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.traderId);
    }

    public static RequestTraderEditPacket decode(FriendlyByteBuf buf) {
        return new RequestTraderEditPacket(buf.readUtf());
    }

    public static void handle(RequestTraderEditPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PermissionHandler.isAdmin(player))
                return;

            List<TraderOffer> offers = TraderOfferManager.getInstance().getOffers(packet.traderId);
            String nameRaw = "";
            for (TraderEntity e : player.serverLevel().getEntitiesOfClass(TraderEntity.class,
                    player.getBoundingBox().inflate(128))) {
                if (e.getTraderId().equals(packet.traderId)) {
                    nameRaw = e.getCustomNameRaw();
                    break;
                }
            }
            final String name = nameRaw;
            NetworkHooks.openScreen(player, new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return Component.translatable("bellamod.trader.edit.title");
                }

                @Override
                public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
                    SimpleContainer template = new SimpleContainer(TraderEditMenu.TEMPLATE_SLOTS);
                    TraderEditMenu.populateTemplateFromOffers(template, offers);
                    return new TraderEditMenu(id, inv, packet.traderId, name, offers, template);
                }
            }, buf -> TraderEditMenu.writeToBuffer(buf, packet.traderId, name, offers));
        });
        ctx.get().setPacketHandled(true);
    }
}
