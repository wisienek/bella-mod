package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.CuriosLayoutLoader;
import net.wisienek.bellamod.util.CuriosSnapshotUtil;

import java.util.function.Supplier;

public class RequestCharacterDataPacket {

	public RequestCharacterDataPacket() {
	}

	public static void encode(RequestCharacterDataPacket packet, FriendlyByteBuf buf) {
	}

	public static RequestCharacterDataPacket decode(FriendlyByteBuf buf) {
		return new RequestCharacterDataPacket();
	}

	public static void handle(RequestCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer player = ctx.get().getSender();
			if (player == null)
				return;

			PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());
			var curiosSnapshot = CuriosSnapshotUtil.createSnapshot(player);
			var server = player.getServer();
			var layout = server != null
					? CuriosLayoutLoader.loadFromServer(server.getResourceManager())
					: java.util.Optional.<net.minecraft.nbt.CompoundTag>empty();
			NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data, false, curiosSnapshot,
					layout.orElse(null)));
		});
		ctx.get().setPacketHandled(true);
	}
}
