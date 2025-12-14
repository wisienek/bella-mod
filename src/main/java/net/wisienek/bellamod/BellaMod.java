package net.wisienek.bellamod;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.reload.AbilityTemplateReloadListener;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;
import org.slf4j.Logger;

@Mod( BellaMod.MOD_ID )
public class BellaMod {
	public static final String MOD_ID = "bellamod";
	public static final Logger LOGGER = LogUtils.getLogger();

	public BellaMod () {
		IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

		modEventBus.addListener(this::commonSetup);

		MinecraftForge.EVENT_BUS.register(this);
		MinecraftForge.EVENT_BUS.register(new ServerEventHandler());
		modEventBus.addListener(this::addCreative);

		LOGGER.info("BellaMod initializing...");
	}

	private void commonSetup (final FMLCommonSetupEvent event) {
		LOGGER.info("BellaMod common setup");

		event.enqueueWork(NetworkHandler::register);
		PermissionHandler.initialize();
	}

	private void addCreative (BuildCreativeModeTabContentsEvent event) {
	}

	@SubscribeEvent
	public void onServerStarting (ServerStartingEvent event) {
		LOGGER.info("BellaMod server starting - initializing data managers");

		PermissionHandler.initialize();
		CharacterDataManager.getInstance().initialize(event.getServer());

		LOGGER.info("BellaMod server startup complete");
	}

	@SubscribeEvent
	public static void onAddReloadListeners (AddReloadListenerEvent event) {
		event.addListener(new AbilityTemplateReloadListener());
	}


	/**
	 * Server event handler for player events and shutdown
	 */
	public static class ServerEventHandler {

		@SubscribeEvent
		public void onPlayerLogin (PlayerEvent.PlayerLoggedInEvent event) {
			if ( event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player ) {
				// Load player's character data when they log in
				CharacterDataManager.getInstance().getOrCreateData(player.getUUID());
				LOGGER.info("Loaded character data for player: {}", player.getName().getString());
			}
		}

		@SubscribeEvent
		public void onPlayerLogout (PlayerEvent.PlayerLoggedOutEvent event) {
			if ( event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player ) {
				// Save and unload player's character data when they log out
				CharacterDataManager.getInstance().saveData(player.getUUID());
				CharacterDataManager.getInstance().unloadData(player.getUUID());
				LOGGER.info("Saved and unloaded character data for player: {}", player.getName().getString());
			}
		}

		@SubscribeEvent
		public void onServerStopping (ServerStoppingEvent event) {
			LOGGER.info("Server stopping - saving all character data");
			CharacterDataManager.getInstance().saveAll();
		}
	}

	@Mod.EventBusSubscriber( modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT )
	public static class ClientModEvents {
		@SubscribeEvent
		public static void onClientSetup (FMLClientSetupEvent event) {
			LOGGER.info("BellaMod client setup");
			// Client-side initialization will be added here
		}
	}
}