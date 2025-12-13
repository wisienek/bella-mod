package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;

import java.util.function.Supplier;

/**
 * Packet sent from client to server when player opens their character screen
 * Server responds by sending the player's character data back to the client
 */
public class OpenCharacterScreenPacket {

	/**
	 * Empty constructor - this packet carries no data
	 */
	public OpenCharacterScreenPacket () {
	}

	/**
	 * Encode packet data to buffer
	 *
	 * @param packet The packet instance
	 * @param buf    The buffer to write to
	 */
	public static void encode (OpenCharacterScreenPacket packet, FriendlyByteBuf buf) {
		// No data to encode - this is just a request packet
	}

	/**
	 * Decode packet data from buffer
	 *
	 * @param buf The buffer to read from
	 * @return New packet instance
	 */
	public static OpenCharacterScreenPacket decode (FriendlyByteBuf buf) {
		return new OpenCharacterScreenPacket();
	}

	/**
	 * Handle the packet on the server side
	 *
	 * @param packet The packet instance
	 * @param ctx    The network context
	 */
	public static void handle (OpenCharacterScreenPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			// Get the player who sent the packet
			ServerPlayer player = ctx.get().getSender();

			if ( player != null ) {
				BellaMod.LOGGER.debug("Player {} requested character screen data", player.getName().getString());

				// Load or create character data for this player
				PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());

				// Send the character data back to the client
				NetworkHandler.INSTANCE.sendTo(new SyncCharacterDataPacket(data), player.connection.connection,
				                               NetworkDirection.PLAY_TO_CLIENT);

				BellaMod.LOGGER.debug("Sent character data to player {}", player.getName().getString());
			}
			else {
				BellaMod.LOGGER.warn("Received OpenCharacterScreenPacket with null sender!");
			}
		});

		ctx.get().setPacketHandled(true);
	}
}