package net.wisienek.bellamod.network.packets;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.function.Supplier;

public class SyncCharacterDataPacket {

	private final CompoundTag data;

	public SyncCharacterDataPacket (PlayerCharacterData characterData) {
		this.data = characterData.serializeNBT();
	}

	public SyncCharacterDataPacket (CompoundTag data) {
		this.data = data;
	}

	public static void encode (SyncCharacterDataPacket packet, FriendlyByteBuf buf) {
		buf.writeNbt(packet.data);
	}

	public static SyncCharacterDataPacket decode (FriendlyByteBuf buf) {
		return new SyncCharacterDataPacket(buf.readNbt());
	}

	public static void handle (SyncCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
			if ( packet.data != null ) {
				ClientCharacterDataCache.setData(packet.data);
			}
		}));
		ctx.get().setPacketHandled(true);
	}
}
