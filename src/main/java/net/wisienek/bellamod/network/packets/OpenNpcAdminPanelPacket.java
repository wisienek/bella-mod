package net.wisienek.bellamod.network.packets;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.gui.screens.NpcAdminPanelScreen;

import java.util.function.Supplier;

public class OpenNpcAdminPanelPacket {

    private final String traderId;
    private final int entityId;
    private final String displayName;

    public OpenNpcAdminPanelPacket(String traderId, int entityId, String displayName) {
        this.traderId = traderId;
        this.entityId = entityId;
        this.displayName = displayName;
    }

    public static void encode(OpenNpcAdminPanelPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.traderId);
        buf.writeInt(packet.entityId);
        buf.writeUtf(packet.displayName);
    }

    public static OpenNpcAdminPanelPacket decode(FriendlyByteBuf buf) {
        return new OpenNpcAdminPanelPacket(buf.readUtf(), buf.readInt(), buf.readUtf());
    }

    public static void handle(OpenNpcAdminPanelPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(packet));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(OpenNpcAdminPanelPacket packet) {
        Minecraft.getInstance().setScreen(
                new NpcAdminPanelScreen(packet.traderId, packet.entityId, packet.displayName));
    }
}
