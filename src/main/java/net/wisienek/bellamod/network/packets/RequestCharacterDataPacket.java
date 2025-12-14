package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.data.CharacterDataManager;

import java.util.function.Supplier;

/**
 * Client -> Server
 * Requests the sender's character data
 */
public class RequestCharacterDataPacket {

	public RequestCharacterDataPacket () { }

	public static void encode (RequestCharacterDataPacket packet, FriendlyByteBuf buf) {
		// nothing to encode
	}

	public static RequestCharacterDataPacket decode (FriendlyByteBuf buf) {
		return new RequestCharacterDataPacket();
	}

	public static void handle (RequestCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer player = ctx.get().getSender();
			if ( player == null ) return;

			var data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());

			// respond with sync packet
			net.wisienek.bellamod.network.NetworkHandler.INSTANCE.sendTo(new SyncCharacterDataPacket(data),
			                                                             player.connection.connection,
			                                                             net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT);
		});

		ctx.get().setPacketHandled(true);
	}
}
