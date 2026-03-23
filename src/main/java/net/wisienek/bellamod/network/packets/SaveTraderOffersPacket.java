package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.trader.TraderOffer;
import net.wisienek.bellamod.trader.TraderOfferManager;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SaveTraderOffersPacket {

    private final String traderId;
    private final List<TraderOffer> offers;

    public SaveTraderOffersPacket(String traderId, List<TraderOffer> offers) {
        this.traderId = traderId;
        this.offers = new ArrayList<>(offers);
    }

    public static void encode(SaveTraderOffersPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.traderId);
        buf.writeInt(packet.offers.size());
        for (TraderOffer offer : packet.offers)
            offer.encode(buf);
    }

    public static SaveTraderOffersPacket decode(FriendlyByteBuf buf) {
        String traderId = buf.readUtf();
        int count = buf.readInt();
        List<TraderOffer> offers = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            offers.add(TraderOffer.decode(buf));
        return new SaveTraderOffersPacket(traderId, offers);
    }

    public static void handle(SaveTraderOffersPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PermissionHandler.isAdmin(player))
                return;
            TraderOfferManager.getInstance().setOffers(packet.traderId, packet.offers);
        });
        ctx.get().setPacketHandled(true);
    }
}
