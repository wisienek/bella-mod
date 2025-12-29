package net.wisienek.bellamod.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.wisienek.bellamod.BellaMod;
import net.minecraft.server.MinecraftServer;
import net.wisienek.bellamod.network.packets.AdminActionPacket;
import net.wisienek.bellamod.network.packets.CreateCustomAbilityPacket;
import net.wisienek.bellamod.network.packets.ImportAbilitiesPacket;
import net.wisienek.bellamod.network.packets.RequestAbilityPacket;
import net.wisienek.bellamod.network.packets.RequestAdminPanelPacket;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;
import net.wisienek.bellamod.network.packets.RequestKnownPlayersPacket;
import net.wisienek.bellamod.network.packets.SyncAbilityTemplatesPacket;
import net.wisienek.bellamod.network.packets.SyncCharacterDataPacket;
import net.wisienek.bellamod.network.packets.SyncKnownPlayersPacket;
import net.wisienek.bellamod.network.packets.UpdateProfilePacket;
import net.wisienek.bellamod.network.packets.UpdateCustomAbilityPacket;
import net.wisienek.bellamod.network.packets.RequestPendingAbilitiesPacket;
import net.wisienek.bellamod.network.packets.SyncPendingAbilitiesPacket;
import net.wisienek.bellamod.network.packets.CreateRacePacket;
import net.wisienek.bellamod.network.packets.OpenBaseAdminPanelPacket;
import net.wisienek.bellamod.network.packets.SyncRaceTemplatesPacket;
import net.wisienek.bellamod.network.packets.UpdateRacePacket;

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

		INSTANCE.messageBuilder(RequestAdminPanelPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(RequestAdminPanelPacket::decode)
				.encoder(RequestAdminPanelPacket::encode)
				.consumerMainThread(RequestAdminPanelPacket::handle)
				.add();

		INSTANCE.messageBuilder(AdminActionPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(AdminActionPacket::decode)
				.encoder(AdminActionPacket::encode)
				.consumerMainThread(AdminActionPacket::handle)
				.add();

		INSTANCE.messageBuilder(CreateCustomAbilityPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(CreateCustomAbilityPacket::decode)
				.encoder(CreateCustomAbilityPacket::encode)
				.consumerMainThread(CreateCustomAbilityPacket::handle)
				.add();

		INSTANCE.messageBuilder(RequestKnownPlayersPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(RequestKnownPlayersPacket::decode)
				.encoder(RequestKnownPlayersPacket::encode)
				.consumerMainThread(RequestKnownPlayersPacket::handle)
				.add();

		INSTANCE.messageBuilder(SyncKnownPlayersPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(SyncKnownPlayersPacket::decode)
				.encoder(SyncKnownPlayersPacket::encode)
				.consumerMainThread(SyncKnownPlayersPacket::handle)
				.add();

		INSTANCE.messageBuilder(UpdateCustomAbilityPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(UpdateCustomAbilityPacket::decode)
				.encoder(UpdateCustomAbilityPacket::encode)
				.consumerMainThread(UpdateCustomAbilityPacket::handle)
				.add();

		INSTANCE.messageBuilder(ImportAbilitiesPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(ImportAbilitiesPacket::decode)
				.encoder(ImportAbilitiesPacket::encode)
				.consumerMainThread(ImportAbilitiesPacket::handle)
				.add();

		INSTANCE.messageBuilder(RequestPendingAbilitiesPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(RequestPendingAbilitiesPacket::decode)
				.encoder(RequestPendingAbilitiesPacket::encode)
				.consumerMainThread(RequestPendingAbilitiesPacket::handle)
				.add();

		INSTANCE.messageBuilder(SyncPendingAbilitiesPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(SyncPendingAbilitiesPacket::decode)
				.encoder(SyncPendingAbilitiesPacket::encode)
				.consumerMainThread(SyncPendingAbilitiesPacket::handle)
				.add();

		INSTANCE.messageBuilder(OpenBaseAdminPanelPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(OpenBaseAdminPanelPacket::decode)
				.encoder(OpenBaseAdminPanelPacket::encode)
				.consumerMainThread(OpenBaseAdminPanelPacket::handle)
				.add();

		INSTANCE.messageBuilder(SyncRaceTemplatesPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(SyncRaceTemplatesPacket::decode)
				.encoder(SyncRaceTemplatesPacket::encode)
				.consumerMainThread(SyncRaceTemplatesPacket::handle)
				.add();

		INSTANCE.messageBuilder(CreateRacePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(CreateRacePacket::decode)
				.encoder(CreateRacePacket::encode)
				.consumerMainThread(CreateRacePacket::handle)
				.add();

		INSTANCE.messageBuilder(UpdateRacePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(UpdateRacePacket::decode)
				.encoder(UpdateRacePacket::encode)
				.consumerMainThread(UpdateRacePacket::handle)
				.add();

		BellaMod.LOGGER.info("Registered {} network packets", packetId);
	}

	public static <T> void sendToClient(ServerPlayer player, T packet) {
		INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), packet);
	}

	public static <T> void sendToServer(T packet) {
		INSTANCE.sendToServer(packet);
	}

	public static <T> void broadcastToAll(MinecraftServer server, T packet) {
		INSTANCE.send(PacketDistributor.ALL.noArg(), packet);
	}
}