package net.wisienek.bellamod;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DataPackRegistryEvent;
import java.util.ArrayList;
import java.util.List;

import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.ModRegistries;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.SyncAbilityTemplatesPacket;
import net.wisienek.bellamod.network.packets.SyncCharacterDataPacket;
import net.wisienek.bellamod.network.packets.SyncRaceTemplatesPacket;
import net.wisienek.bellamod.util.AbilityTemplateFileManager;
import net.wisienek.bellamod.util.PermissionHandler;
import net.wisienek.bellamod.util.RaceTemplateFileManager;
import org.slf4j.Logger;

@Mod(BellaMod.MOD_ID)
public class BellaMod {
	public static final String MOD_ID = "bellamod";
	public static final Logger LOGGER = LogUtils.getLogger();

	public BellaMod() {
		IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

		modEventBus.addListener(this::commonSetup);
		modEventBus.addListener(BellaMod::onNewDataPackRegistry);

		MinecraftForge.EVENT_BUS.register(this);
		MinecraftForge.EVENT_BUS.register(new ServerEventHandler());
		modEventBus.addListener(this::addCreative);

		LOGGER.info("BellaMod initializing...");
	}

	private void commonSetup(final FMLCommonSetupEvent event) {
		LOGGER.info("BellaMod common setup");

		event.enqueueWork(NetworkHandler::register);
		PermissionHandler.initialize();
	}

	public static void onNewDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
		LOGGER.info("Registering ability templates data pack registry...");
		LOGGER.info("Registry key: {}", ModRegistries.ABILITY_TEMPLATES.location());
		event.dataPackRegistry(ModRegistries.ABILITY_TEMPLATES, AbilityTemplate.CODEC);
		LOGGER.info(
				"Ability templates data pack registry registered. Files should be in: data/bellamod/bellamod/ability_templates/");

		LOGGER.info("Registering race templates data pack registry...");
		LOGGER.info("Registry key: {}", ModRegistries.RACE_TEMPLATES.location());
		event.dataPackRegistry(ModRegistries.RACE_TEMPLATES, RaceTemplate.CODEC);
		LOGGER.info(
				"Race templates data pack registry registered. Files should be in: data/bellamod/bellamod/race_templates/");
	}

	private void addCreative(BuildCreativeModeTabContentsEvent event) {
	}

	@SubscribeEvent
	public void onServerStarting(ServerStartingEvent event) {
		LOGGER.info("BellaMod server starting - initializing data managers");

		PermissionHandler.initialize();
		CharacterDataManager.getInstance().initialize(event.getServer());

		AbilityTemplateFileManager.copyDefaultTemplates(event.getServer());

		AbilityTemplateFileManager.handleDeletedAbilities(event.getServer());

		AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
		manager.populateFromRegistry(event.getServer());

		LOGGER.info("Ability templates loaded on server: {}", manager.size());
		if (manager.size() == 0) {
			LOGGER.warn(
					"No ability templates found! Check if files exist in data/bellamod/bellamod/ability_templates/");
			LOGGER.warn("Registry key: {}", ModRegistries.ABILITY_TEMPLATES.location());
		}

		// Initialize race templates
		RaceTemplateFileManager.copyDefaultTemplates(event.getServer());

		RaceTemplateManager raceManager = RaceTemplateManager.getInstance();
		raceManager.populateFromRegistry(event.getServer());

		LOGGER.info("Race templates loaded on server: {}", raceManager.size());
		if (raceManager.size() == 0) {
			LOGGER.warn(
					"No race templates found! Check if files exist in data/bellamod/bellamod/race_templates/");
			LOGGER.warn("Registry key: {}", ModRegistries.RACE_TEMPLATES.location());
		}

		LOGGER.info("BellaMod server startup complete");
	}

	@SubscribeEvent
	public static void onAddReloadListeners(AddReloadListenerEvent event) {
		LOGGER.info("Datapack reload listener added - ability templates will be loaded from registry");
	}

	/**
	 * Server event handler for player events and shutdown
	 */
	public static class ServerEventHandler {

		@SubscribeEvent
		public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
			if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
				CharacterDataManager.getInstance().getOrCreateData(player.getUUID());
				LOGGER.info("Loaded character data for player: {}", player.getName().getString());

				AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
				List<AbilityTemplate> templates = new ArrayList<>(manager.getAll());
				NetworkHandler.sendToClient(player, new SyncAbilityTemplatesPacket(templates));
				LOGGER.info("Sent {} ability templates to player: {}", templates.size(),
						player.getName().getString());

				RaceTemplateManager raceManager = RaceTemplateManager.getInstance();
				List<RaceTemplate> raceTemplates = new ArrayList<>(raceManager.getAll());
				NetworkHandler.sendToClient(player, new SyncRaceTemplatesPacket(raceTemplates));
				LOGGER.info("Sent {} race templates to player: {}", raceTemplates.size(),
						player.getName().getString());
			}
		}

		@SubscribeEvent
		public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
			if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
				// Save and unload player's character data when they log out
				CharacterDataManager.getInstance().saveData(player.getUUID());
				CharacterDataManager.getInstance().unloadData(player.getUUID());
				LOGGER.info("Saved and unloaded character data for player: {}", player.getName().getString());
			}
		}

		@SubscribeEvent
		public void onServerStopping(ServerStoppingEvent event) {
			LOGGER.info("Server stopping - saving all character data");
			CharacterDataManager.getInstance().saveAll();
		}

		@SubscribeEvent
		public void onPlayerInteractEntity(PlayerInteractEvent.EntityInteract event) {
			if (event.getTarget() instanceof Player targetPlayer && event.getEntity() instanceof ServerPlayer admin) {
				if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND &&
						admin.getMainHandItem().isEmpty()) {
					if (PermissionHandler.canOpenAdminPanel(admin)) {
						NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(
								CharacterDataManager.getInstance().getOrCreateData(targetPlayer.getUUID()), true));
						event.setCanceled(true);
					}
				}
			}
		}

		@SubscribeEvent
		public void onRegisterCommands(RegisterCommandsEvent event) {
			event.getDispatcher().register(Commands.literal("adminpanel")
					.requires(source -> source.hasPermission(2) ||
							(source.getEntity() instanceof ServerPlayer player &&
									PermissionHandler.canOpenAdminPanel(player)))
					.executes(context -> {
						ServerPlayer admin = context.getSource().getPlayerOrException();

						if (!PermissionHandler.canOpenAdminPanel(admin)) {
							context.getSource()
									.sendFailure(Component.translatable("bellamod.admin.no_permission"));
							return 0;
						}

						// Open base admin panel (no player context)
						NetworkHandler.sendToClient(admin,
								new net.wisienek.bellamod.network.packets.OpenBaseAdminPanelPacket());
						context.getSource()
								.sendSuccess(() -> Component.translatable("bellamod.admin.base_panel.opened"), true);
						return 1;
					})
					.then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player())
							.executes(context -> {
								ServerPlayer admin = context.getSource().getPlayerOrException();
								ServerPlayer target = net.minecraft.commands.arguments.EntityArgument.getPlayer(context,
										"player");

								if (!PermissionHandler.canOpenAdminPanel(admin)) {
									context.getSource()
											.sendFailure(Component.translatable("bellamod.admin.no_permission"));
									return 0;
								}

								NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(
										CharacterDataManager.getInstance().getOrCreateData(target.getUUID()), true));
								context.getSource()
										.sendSuccess(() -> Component.translatable("bellamod.admin.panel.opened",
												target.getName().getString()), true);
								return 1;
							})));
		}
	}

	@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
	public static class ClientModEvents {
		@SubscribeEvent
		public static void onClientSetup(FMLClientSetupEvent event) {
			LOGGER.info("BellaMod client setup");
			// Client-side initialization will be added here
		}
	}
}