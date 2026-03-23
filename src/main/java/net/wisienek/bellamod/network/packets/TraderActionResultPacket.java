package net.wisienek.bellamod.network.packets;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.gui.screens.TraderScreen;

import java.util.function.Supplier;

public class TraderActionResultPacket {

    private final boolean success;
    private final String message;

    public TraderActionResultPacket(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public static void encode(TraderActionResultPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.success);
        buf.writeUtf(packet.message);
    }

    public static TraderActionResultPacket decode(FriendlyByteBuf buf) {
        return new TraderActionResultPacket(buf.readBoolean(), buf.readUtf());
    }

    public static void handle(TraderActionResultPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(packet));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(TraderActionResultPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TraderScreen screen) {
            screen.onPurchaseResult(packet.success, packet.message);
        }
    }
}
