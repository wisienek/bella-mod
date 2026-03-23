package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.trader.TraderOffer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class OpenTraderEditPacket {

    private final String traderId;
    private final String displayNameRaw;
    private final List<TraderOffer> offers;

    public OpenTraderEditPacket(String traderId, String displayNameRaw, List<TraderOffer> offers) {
        this.traderId = traderId;
        this.displayNameRaw = displayNameRaw != null ? displayNameRaw : "";
        this.offers = new ArrayList<>(offers);
    }

    public static void encode(OpenTraderEditPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.traderId);
        buf.writeUtf(packet.displayNameRaw);
        buf.writeInt(packet.offers.size());
        for (TraderOffer offer : packet.offers)
            offer.encode(buf);
    }

    public static OpenTraderEditPacket decode(FriendlyByteBuf buf) {
        String traderId = buf.readUtf();
        String displayNameRaw = buf.readUtf();
        int count = buf.readInt();
        List<TraderOffer> offers = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            offers.add(TraderOffer.decode(buf));
        return new OpenTraderEditPacket(traderId, displayNameRaw, offers);
    }

    public static void handle(OpenTraderEditPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(packet));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(OpenTraderEditPacket packet) {
    }
}
