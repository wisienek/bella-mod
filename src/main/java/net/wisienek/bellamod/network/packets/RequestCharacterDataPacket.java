package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;

import java.util.function.Supplier;

public class RequestCharacterDataPacket {

	public RequestCharacterDataPacket () { }

	public static void encode (RequestCharacterDataPacket packet, FriendlyByteBuf buf) { }

	public static RequestCharacterDataPacket decode (FriendlyByteBuf buf) {
		return new RequestCharacterDataPacket();
	}

	public static void handle (RequestCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer player = ctx.get().getSender();
			if ( player == null ) return;

			PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());
			NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
		});
		ctx.get().setPacketHandled(true);
	}
}
