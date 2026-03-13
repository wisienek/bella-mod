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
	private final CompoundTag curiosData;
	private final CompoundTag curiosLayout;
	private final boolean isAdminPanel;

	public SyncCharacterDataPacket(PlayerCharacterData characterData) {
		this(characterData.serializeNBT(), false, null, null);
	}

	public SyncCharacterDataPacket(PlayerCharacterData characterData, boolean isAdminPanel) {
		this(characterData.serializeNBT(), isAdminPanel, null, null);
	}

	public SyncCharacterDataPacket(PlayerCharacterData characterData, boolean isAdminPanel, CompoundTag curiosData) {
		this(characterData.serializeNBT(), isAdminPanel, curiosData, null);
	}

	public SyncCharacterDataPacket(PlayerCharacterData characterData, boolean isAdminPanel, CompoundTag curiosData,
			CompoundTag curiosLayout) {
		this(characterData.serializeNBT(), isAdminPanel, curiosData, curiosLayout);
	}

	public SyncCharacterDataPacket(CompoundTag data) {
		this(data, false, null, null);
	}

	public SyncCharacterDataPacket(CompoundTag data, boolean isAdminPanel) {
		this(data, isAdminPanel, null, null);
	}

	public SyncCharacterDataPacket(CompoundTag data, boolean isAdminPanel, CompoundTag curiosData) {
		this(data, isAdminPanel, curiosData, null);
	}

	public SyncCharacterDataPacket(CompoundTag data, boolean isAdminPanel, CompoundTag curiosData,
			CompoundTag curiosLayout) {
		this.data = data;
		this.curiosData = curiosData;
		this.curiosLayout = curiosLayout;
		this.isAdminPanel = isAdminPanel;
	}

	public static void encode(SyncCharacterDataPacket packet, FriendlyByteBuf buf) {
		buf.writeNbt(packet.data);
		buf.writeBoolean(packet.isAdminPanel);
		boolean hasCuriosData = packet.curiosData != null && !packet.curiosData.isEmpty();
		buf.writeBoolean(hasCuriosData);
		if (hasCuriosData) {
			buf.writeNbt(packet.curiosData);
		}
		boolean hasLayout = packet.curiosLayout != null && !packet.curiosLayout.isEmpty();
		buf.writeBoolean(hasLayout);
		if (hasLayout) {
			buf.writeNbt(packet.curiosLayout);
		}
	}

	public static SyncCharacterDataPacket decode(FriendlyByteBuf buf) {
		CompoundTag data = buf.readNbt();
		boolean isAdminPanel = buf.readBoolean();
		CompoundTag curiosData = null;
		if (buf.readableBytes() > 0 && buf.readBoolean()) {
			curiosData = buf.readNbt();
		}
		CompoundTag curiosLayout = null;
		if (buf.readableBytes() > 0 && buf.readBoolean()) {
			curiosLayout = buf.readNbt();
		}
		return new SyncCharacterDataPacket(data, isAdminPanel, curiosData, curiosLayout);
	}

	public static void handle(SyncCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
			if (packet.data == null)
				return;

			String handlerMethod = packet.isAdminPanel
					? "handleSyncCharacterData"
					: (packet.data.contains("PlayerUUID") ? "handleSyncCharacterDataViewOnly" : null);

			if (handlerMethod != null) {
				try {
					Class<?> handlerClass = Class.forName("net.wisienek.bellamod.client.ClientPacketHandlers");
					try {
						handlerClass.getMethod(handlerMethod, CompoundTag.class, CompoundTag.class, CompoundTag.class)
								.invoke(null, packet.data, packet.curiosData, packet.curiosLayout);
					} catch (NoSuchMethodException e) {
						handlerClass.getMethod(handlerMethod, CompoundTag.class, CompoundTag.class)
								.invoke(null, packet.data, packet.curiosData);
					}
				} catch (ClassNotFoundException e) {
					ClientCharacterDataCache.setData(packet.data);
				} catch (Exception e) {
					net.wisienek.bellamod.BellaMod.LOGGER.error("Error handling character data packet", e);
					ClientCharacterDataCache.setData(packet.data);
				}
			} else {
				ClientCharacterDataCache.setData(packet.data);
			}
		}));
		ctx.get().setPacketHandled(true);
	}
}
