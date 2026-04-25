package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.ClientPacketHandlers;

import java.util.function.Supplier;

public class OpenBaseAdminPanelPacket {

    public OpenBaseAdminPanelPacket() {
    }

    public static void encode(OpenBaseAdminPanelPacket packet, FriendlyByteBuf buf) {
    }

    public static OpenBaseAdminPanelPacket decode(FriendlyByteBuf buf) {
        return new OpenBaseAdminPanelPacket();
    }

    public static void handle(OpenBaseAdminPanelPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> ClientPacketHandlers::handleOpenBaseAdminPanel));
        ctx.get().setPacketHandled(true);
    }
}
