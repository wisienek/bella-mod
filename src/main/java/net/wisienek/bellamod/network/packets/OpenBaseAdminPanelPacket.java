package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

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
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            try {
                Class<?> handlerClass = Class.forName("net.wisienek.bellamod.client.ClientPacketHandlers");
                handlerClass.getMethod("handleOpenBaseAdminPanel").invoke(null);
            } catch (ClassNotFoundException e) {
                net.wisienek.bellamod.BellaMod.LOGGER.error("ClientPacketHandlers not found", e);
            } catch (Exception e) {
                net.wisienek.bellamod.BellaMod.LOGGER.error("Error handling OpenBaseAdminPanelPacket", e);
            }
        }));
        ctx.get().setPacketHandled(true);
    }
}
