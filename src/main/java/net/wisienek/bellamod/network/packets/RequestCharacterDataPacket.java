package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Packet sent from client to server to request character data for a specific player
 * Can be used to view own data or (with permissions) view another player's data
 */
public class RequestCharacterDataPacket {

	private final UUID targetPlayerUUID;

	/**
	 * Request character data for a specific player
	 *
	 * @param targetPlayerUUID The UUID of the player whose data to request
	 */
	public RequestCharacterDataPacket (UUID targetPlayerUUID) {
		this.targetPlayerUUID = targetPlayerUUID;
	}

	/**
	 * Encode packet data to buffer
	 *
	 * @param packet The packet instance
	 * @param buf    The buffer to write to
	 */
	public static void encode (RequestCharacterDataPacket packet, FriendlyByteBuf buf) {
		buf.writeUUID(packet.targetPlayerUUID);
	}

	/**
	 * Decode packet data from buffer
	 *
	 * @param buf The buffer to read from
	 * @return New packet instance
	 */
	public static RequestCharacterDataPacket decode (FriendlyByteBuf buf) {
		UUID targetPlayerUUID = buf.readUUID();
		return new RequestCharacterDataPacket(targetPlayerUUID);
	}

	/**
	 * Handle the packet on the server side
	 *
	 * @param packet The packet instance
	 * @param ctx    The network context
	 */
	public static void handle (RequestCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer requester = ctx.get().getSender();

			if ( requester == null ) {
				BellaMod.LOGGER.warn("Received RequestCharacterDataPacket with null sender!");
				return;
			}

			// Check if requesting own data or another player's data
			boolean requestingOwnData = requester.getUUID().equals(packet.targetPlayerUUID);

			if ( requestingOwnData ) {
				// Always allow viewing own data
				BellaMod.LOGGER.debug("Player {} requested their own character data", requester.getName().getString());

				PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(packet.targetPlayerUUID);

				NetworkHandler.INSTANCE.sendTo(new SyncCharacterDataPacket(data), requester.connection.connection,
				                               NetworkDirection.PLAY_TO_CLIENT);

			}
			else {
				// Check permission to view other players' data
				if ( PermissionHandler.canViewAllStats(requester) ) {
					BellaMod.LOGGER.debug("Player {} (admin) requested character data for UUID: {}",
					                      requester.getName().getString(), packet.targetPlayerUUID);

					PlayerCharacterData data = CharacterDataManager.getInstance().getData(packet.targetPlayerUUID);

					if ( data != null ) {
						NetworkHandler.INSTANCE.sendTo(new SyncCharacterDataPacket(data), requester.connection.connection,
						                               NetworkDirection.PLAY_TO_CLIENT);
					}
					else {
						BellaMod.LOGGER.warn("Player {} requested data for UUID {} but no data exists",
						                     requester.getName().getString(), packet.targetPlayerUUID);
					}
				}
				else {
					// No permission
					BellaMod.LOGGER.warn("Player {} attempted to request character data for UUID {} without permission",
					                     requester.getName().getString(), packet.targetPlayerUUID);
				}
			}
		});

		ctx.get().setPacketHandled(true);
	}

	/**
	 * Get the target player UUID
	 *
	 * @return The UUID of the player whose data is being requested
	 */
	public UUID getTargetPlayerUUID () {
		return targetPlayerUUID;
	}
}