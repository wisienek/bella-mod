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
import net.wisienek.bellamod.network.packets.SubmitCharacterCreationPacket;
import net.wisienek.bellamod.network.packets.ResetCharacterDataPacket;
import net.wisienek.bellamod.network.packets.RequestServerConfigPacket;
import net.wisienek.bellamod.network.packets.SyncServerConfigPacket;
import net.wisienek.bellamod.network.packets.UpdateServerConfigPacket;
import net.wisienek.bellamod.network.packets.RequestInitialSkillPointsPacket;
import net.wisienek.bellamod.network.packets.SyncInitialSkillPointsPacket;
import net.wisienek.bellamod.network.packets.TraderActionPacket;
import net.wisienek.bellamod.network.packets.TraderActionResultPacket;
import net.wisienek.bellamod.network.packets.OpenNpcAdminPanelPacket;
import net.wisienek.bellamod.network.packets.SpawnTraderPacket;
import net.wisienek.bellamod.network.packets.RequestTraderEditPacket;
import net.wisienek.bellamod.network.packets.SaveTraderOffersPacket;
import net.wisienek.bellamod.network.packets.OpenTraderEditPacket;
import net.wisienek.bellamod.network.packets.UpdateTraderNamePacket;
import net.wisienek.bellamod.network.packets.TraderManagePacket;
import net.wisienek.bellamod.network.packets.BatchApplyAbilityPacket;
import net.wisienek.bellamod.network.packets.PlaceTraderFromShardPacket;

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

		INSTANCE.messageBuilder(SubmitCharacterCreationPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(SubmitCharacterCreationPacket::decode)
				.encoder(SubmitCharacterCreationPacket::encode)
				.consumerMainThread(SubmitCharacterCreationPacket::handle)
				.add();

		INSTANCE.messageBuilder(ResetCharacterDataPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(ResetCharacterDataPacket::decode)
				.encoder(ResetCharacterDataPacket::encode)
				.consumerMainThread(ResetCharacterDataPacket::handle)
				.add();

		INSTANCE.messageBuilder(RequestServerConfigPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(RequestServerConfigPacket::decode)
				.encoder(RequestServerConfigPacket::encode)
				.consumerMainThread(RequestServerConfigPacket::handle)
				.add();

		INSTANCE.messageBuilder(SyncServerConfigPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(SyncServerConfigPacket::decode)
				.encoder(SyncServerConfigPacket::encode)
				.consumerMainThread(SyncServerConfigPacket::handle)
				.add();

		INSTANCE.messageBuilder(UpdateServerConfigPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(UpdateServerConfigPacket::decode)
				.encoder(UpdateServerConfigPacket::encode)
				.consumerMainThread(UpdateServerConfigPacket::handle)
				.add();

		INSTANCE.messageBuilder(RequestInitialSkillPointsPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(RequestInitialSkillPointsPacket::decode)
				.encoder(RequestInitialSkillPointsPacket::encode)
				.consumerMainThread(RequestInitialSkillPointsPacket::handle)
				.add();

		INSTANCE.messageBuilder(SyncInitialSkillPointsPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(SyncInitialSkillPointsPacket::decode)
				.encoder(SyncInitialSkillPointsPacket::encode)
				.consumerMainThread(SyncInitialSkillPointsPacket::handle)
				.add();

		INSTANCE.messageBuilder(TraderActionPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(TraderActionPacket::decode)
				.encoder(TraderActionPacket::encode)
				.consumerMainThread(TraderActionPacket::handle)
				.add();

		INSTANCE.messageBuilder(TraderActionResultPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(TraderActionResultPacket::decode)
				.encoder(TraderActionResultPacket::encode)
				.consumerMainThread(TraderActionResultPacket::handle)
				.add();

		INSTANCE.messageBuilder(OpenNpcAdminPanelPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(OpenNpcAdminPanelPacket::decode)
				.encoder(OpenNpcAdminPanelPacket::encode)
				.consumerMainThread(OpenNpcAdminPanelPacket::handle)
				.add();

		INSTANCE.messageBuilder(SpawnTraderPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(SpawnTraderPacket::decode)
				.encoder(SpawnTraderPacket::encode)
				.consumerMainThread(SpawnTraderPacket::handle)
				.add();

		INSTANCE.messageBuilder(RequestTraderEditPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(RequestTraderEditPacket::decode)
				.encoder(RequestTraderEditPacket::encode)
				.consumerMainThread(RequestTraderEditPacket::handle)
				.add();

		INSTANCE.messageBuilder(SaveTraderOffersPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(SaveTraderOffersPacket::decode)
				.encoder(SaveTraderOffersPacket::encode)
				.consumerMainThread(SaveTraderOffersPacket::handle)
				.add();

		INSTANCE.messageBuilder(OpenTraderEditPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
				.decoder(OpenTraderEditPacket::decode)
				.encoder(OpenTraderEditPacket::encode)
				.consumerMainThread(OpenTraderEditPacket::handle)
				.add();

		INSTANCE.messageBuilder(UpdateTraderNamePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(UpdateTraderNamePacket::decode)
				.encoder(UpdateTraderNamePacket::encode)
				.consumerMainThread(UpdateTraderNamePacket::handle)
				.add();

		INSTANCE.messageBuilder(TraderManagePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(TraderManagePacket::decode)
				.encoder(TraderManagePacket::encode)
				.consumerMainThread(TraderManagePacket::handle)
				.add();

		INSTANCE.messageBuilder(PlaceTraderFromShardPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(PlaceTraderFromShardPacket::decode)
				.encoder(PlaceTraderFromShardPacket::encode)
				.consumerMainThread(PlaceTraderFromShardPacket::handle)
				.add();

		INSTANCE.messageBuilder(BatchApplyAbilityPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
				.decoder(BatchApplyAbilityPacket::decode)
				.encoder(BatchApplyAbilityPacket::encode)
				.consumerMainThread(BatchApplyAbilityPacket::handle)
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