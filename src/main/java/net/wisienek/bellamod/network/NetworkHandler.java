package net.wisienek.bellamod.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.network.packets.RequestAbilityPacket;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;
import net.wisienek.bellamod.network.packets.SyncAbilityTemplatesPacket;
import net.wisienek.bellamod.network.packets.SyncCharacterDataPacket;
import net.wisienek.bellamod.network.packets.UpdateProfilePacket;

public class NetworkHandler {

	private static final String PROTOCOL_VERSION = "1";
	public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(BellaMod.MOD_ID, "main"), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals,
			PROTOCOL_VERSION::equals);

	private static int packetId = 0;

	private static int id() {
		return packetId++;
	}

	public static void register() {
		BellaMod.LOGGER.info("Registering network packets...");

		INSTANCE.messageBuilder(RequestCharacterDataPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(RequestCharacterDataPacket::decode)
				.encoder(RequestCharacterDataPacket::encode)
				.consumerMainThread(RequestCharacterDataPacket::handle)
				.add();

		INSTANCE.messageBuilder(UpdateProfilePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(UpdateProfilePacket::decode)
				.encoder(UpdateProfilePacket::encode)
				.consumerMainThread(UpdateProfilePacket::handle)
				.add();

		INSTANCE.messageBuilder(SyncCharacterDataPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(SyncCharacterDataPacket::decode)
				.encoder(SyncCharacterDataPacket::encode)
				.consumerMainThread(SyncCharacterDataPacket::handle)
				.add();

		INSTANCE.messageBuilder(RequestAbilityPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(RequestAbilityPacket::decode)
				.encoder(RequestAbilityPacket::encode)
				.consumerMainThread(RequestAbilityPacket::handle)
				.add();

		INSTANCE.messageBuilder(SyncAbilityTemplatesPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(SyncAbilityTemplatesPacket::decode)
				.encoder(SyncAbilityTemplatesPacket::encode)
				.consumerMainThread(SyncAbilityTemplatesPacket::handle)
				.add();

		BellaMod.LOGGER.info("Registered {} network packets", packetId);
	}

	public static <T> void sendToClient(ServerPlayer player, T packet) {
		INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), packet);
	}

	public static <T> void sendToServer(T packet) {
		INSTANCE.sendToServer(packet);
	}
}