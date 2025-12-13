package net.wisienek.bellamod.network.packets;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.function.Supplier;

/**
 * Packet sent from server to client to synchronize character data
 * This is sent when:
 * - Player opens character screen
 * - Player updates their profile
 * - Admin modifies player's data
 */
public class SyncCharacterDataPacket {

	private final CompoundTag data;

	/**
	 * Create packet from PlayerCharacterData
	 *
	 * @param characterData The character data to send
	 */
	public SyncCharacterDataPacket (PlayerCharacterData characterData) {
		this.data = characterData.serializeNBT();
	}

	/**
	 * Create packet from raw NBT data
	 *
	 * @param data The NBT data
	 */
	public SyncCharacterDataPacket (CompoundTag data) {
		this.data = data;
	}

	/**
	 * Encode packet data to buffer
	 *
	 * @param packet The packet instance
	 * @param buf    The buffer to write to
	 */
	public static void encode (SyncCharacterDataPacket packet, FriendlyByteBuf buf) {
		buf.writeNbt(packet.data);
	}

	/**
	 * Decode packet data from buffer
	 *
	 * @param buf The buffer to read from
	 * @return New packet instance
	 */
	public static SyncCharacterDataPacket decode (FriendlyByteBuf buf) {
		CompoundTag data = buf.readNbt();
		return new SyncCharacterDataPacket(data);
	}

	/**
	 * Handle the packet on the client side
	 *
	 * @param packet The packet instance
	 * @param ctx    The network context
	 */
	public static void handle (SyncCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
				if ( packet.data != null ) {
					ClientCharacterDataCache.setData(packet.data);

					BellaMod.LOGGER.debug("Received and cached character data from server");

					if ( packet.data.contains("CharacterName") ) {
						String name = packet.data.getString("CharacterName");
						BellaMod.LOGGER.debug("Character name: {}", name);
					}
				}
				else {
					BellaMod.LOGGER.warn("Received SyncCharacterDataPacket with null data!");
				}
			});
		});

		ctx.get().setPacketHandled(true);
	}

	/**
	 * Get the NBT data from this packet
	 *
	 * @return The character data as NBT
	 */
	public CompoundTag getData () {
		return data;
	}
}