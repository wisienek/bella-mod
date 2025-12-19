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
	private final boolean isAdminPanel;

	public SyncCharacterDataPacket(PlayerCharacterData characterData) {
		this.data = characterData.serializeNBT();
		this.isAdminPanel = false;
	}

	public SyncCharacterDataPacket(PlayerCharacterData characterData, boolean isAdminPanel) {
		this.data = characterData.serializeNBT();
		this.isAdminPanel = isAdminPanel;
	}

	public SyncCharacterDataPacket(CompoundTag data) {
		this.data = data;
		this.isAdminPanel = false;
	}

	public SyncCharacterDataPacket(CompoundTag data, boolean isAdminPanel) {
		this.data = data;
		this.isAdminPanel = isAdminPanel;
	}

	public static void encode(SyncCharacterDataPacket packet, FriendlyByteBuf buf) {
		buf.writeNbt(packet.data);
		buf.writeBoolean(packet.isAdminPanel);
	}

	public static SyncCharacterDataPacket decode(FriendlyByteBuf buf) {
		return new SyncCharacterDataPacket(buf.readNbt(), buf.readBoolean());
	}

	public static void handle(SyncCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
			if (packet.isAdminPanel) {
				try {
					Class<?> handlerClass = Class.forName("net.wisienek.bellamod.client.ClientPacketHandlers");
					handlerClass.getMethod("handleSyncCharacterData", CompoundTag.class).invoke(null, packet.data);
				} catch (ClassNotFoundException e) {
					if (packet.data != null) {
						ClientCharacterDataCache.setData(packet.data);
					}
				} catch (Exception e) {
					net.wisienek.bellamod.BellaMod.LOGGER.error("Error handling admin panel request", e);
					if (packet.data != null) {
						ClientCharacterDataCache.setData(packet.data);
					}
				}
			} else {
				if (packet.data != null) {
					ClientCharacterDataCache.setData(packet.data);
				}
			}
		}));
		ctx.get().setPacketHandled(true);
	}
}
