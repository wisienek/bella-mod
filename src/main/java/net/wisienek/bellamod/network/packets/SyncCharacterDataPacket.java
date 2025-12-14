package net.wisienek.bellamod.network.packets;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server -> Client
 * Synchronizes full character data
 */
public class SyncCharacterDataPacket {

	private final CompoundTag tag;

	public SyncCharacterDataPacket (PlayerCharacterData data) {
		this.tag = data.serializeNBT();
	}

	public SyncCharacterDataPacket (CompoundTag tag) {
		this.tag = tag;
	}

	public static void encode (SyncCharacterDataPacket packet, FriendlyByteBuf buf) {
		buf.writeNbt(packet.tag);
	}

	public static SyncCharacterDataPacket decode (FriendlyByteBuf buf) {
		return new SyncCharacterDataPacket(buf.readNbt());
	}

	public static void handle (SyncCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			CompoundTag tag = packet.tag;
			if ( tag == null ) return;

			UUID playerId = tag.getUUID("PlayerUUID");

			PlayerCharacterData data = new PlayerCharacterData(playerId);
			data.deserializeNBT(tag);

			ClientCharacterDataCache.set(data);
		});

		ctx.get().setPacketHandled(true);
	}
}
