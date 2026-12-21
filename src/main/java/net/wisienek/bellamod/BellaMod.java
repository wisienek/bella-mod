package net.wisienek.bellamod;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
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
import java.util.Map;
import java.util.Set;

import net.minecraft.world.InteractionResult;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.ModRegistries;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.entity.ModEntities;
import net.wisienek.bellamod.entity.TraderEntity;
import net.wisienek.bellamod.entity.client.TraderRenderer;
import net.wisienek.bellamod.item.ModItems;
import net.wisienek.bellamod.menu.ModMenuTypes;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.OpenNpcAdminPanelPacket;
import net.wisienek.bellamod.network.packets.SyncAbilityTemplatesPacket;
import net.wisienek.bellamod.network.packets.SyncCharacterDataPacket;
import net.wisienek.bellamod.network.packets.SyncRaceTemplatesPacket;
import net.wisienek.bellamod.network.packets.SyncServerConfigPacket;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.trader.TraderOfferManager;
import net.wisienek.bellamod.util.AbilityTemplateFileManager;
import net.wisienek.bellamod.util.CuriosLoreValidator;
import net.wisienek.bellamod.util.CuriosSnapshotUtil;
import net.wisienek.bellamod.util.DynamicCurioProvider;
import net.wisienek.bellamod.util.PermissionHandler;
import net.wisienek.bellamod.util.RaceTemplateFileManager;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.ISlotType;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.screens.TraderEditScreen;
import net.wisienek.bellamod.client.gui.screens.TraderScreen;
import net.wisienek.bellamod.commands.AdminPanelCommand;
import net.wisienek.bellamod.commands.CurioNbtCommand;
import net.wisienek.bellamod.commands.ResetCharacterCommand;
import net.wisienek.bellamod.commands.BridgeTestCommand;
import net.wisienek.bellamod.commands.TraderCommand;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(BellaMod.MOD_ID)
public class BellaMod {
	public static final String MOD_ID = "bellamod";
	public static final Logger LOGGER = LogUtils.getLogger();

	public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister
			.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

	public static final RegistryObject<CreativeModeTab> BELLA_TAB = CREATIVE_TABS.register("bella_tab",
			() -> CreativeModeTab.builder()
					.title(net.minecraft.network.chat.Component.translatable("itemGroup.bellamod.bella_tab"))
					.icon(() -> new net.minecraft.world.item.ItemStack(ModItems.AUREN.get()))
					.displayItems((params, output) -> {
						output.accept(ModItems.KOGA.get());
						output.accept(ModItems.LOREN.get());
						output.accept(ModItems.AUREN.get());
						output.accept(ModItems.ADMIN_TOOL.get());
					})
					.build());

	public BellaMod() {
		IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

		ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC, "bellamod-server.toml");

		modEventBus.addListener(this::commonSetup);
		modEventBus.addListener(BellaMod::onNewDataPackRegistry);
		modEventBus.addListener(BellaMod::onEntityAttributeCreation);

		MinecraftForge.EVENT_BUS.register(this);
		MinecraftForge.EVENT_BUS.register(new ServerEventHandler());
		MinecraftForge.EVENT_BUS.register(DynamicCurioProvider.class);

		ModItems.register(modEventBus);
		CREATIVE_TABS.register(modEventBus);
		ModEntities.register(modEventBus);
		ModMenuTypes.register(modEventBus);

		LOGGER.info("BellaMod initializing...");
	}

	private void commonSetup(final FMLCommonSetupEvent event) {
		LOGGER.info("BellaMod common setup");

		event.enqueueWork(() -> {
			NetworkHandler.register();
			CuriosLoreValidator.register();
		});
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

	public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
		event.put(ModEntities.TRADER.get(), TraderEntity.createAttributes().build());
	}

	@SubscribeEvent
	public void onServerStarting(ServerStartingEvent event) {
		LOGGER.info("BellaMod server starting - initializing data managers");

		TraderOfferManager.getInstance().initialize(
				event.getServer().getServerDirectory().toPath().resolve("config"));

		CharacterDataManager.getInstance().initialize(event.getServer());
		AbilityTemplateFileManager.copyDefaultTemplates(event.getServer());
		AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
		manager.populateFromRegistry(event.getServer());
		AbilityTemplateFileManager.loadCustomTemplates(event.getServer());
		AbilityTemplateFileManager.handleDeletedAbilities(event.getServer());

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
	public void onServerStarted(ServerStartedEvent event) {
		BellaMod.LOGGER.info("BellaMod: Updating Curios slot validators...");

		ResourceLocation loreValidator = new ResourceLocation("bellamod", "lore_slot");
		Set<ResourceLocation> onlyLoreValidator = Set.of(loreValidator);

		var server = event.getServer();
		if (server.overworld() == null) {
			BellaMod.LOGGER.error("BellaMod: overworld is NULL after server start!");
			return;
		}

		Map<String, ISlotType> slots = CuriosApi.getSlots(server.overworld());

		if (slots.isEmpty()) {
			BellaMod.LOGGER.warn("BellaMod: No Curios slots found.");
			return;
		}

		slots.forEach((id, slotType) -> {
			try {
				java.lang.reflect.Field field = slotType.getClass().getDeclaredField("validators");
				field.setAccessible(true);
				field.set(slotType, new java.util.HashSet<>(onlyLoreValidator));

				BellaMod.LOGGER.info("BellaMod: Slot '{}' validators set to: {}", id, onlyLoreValidator);
			} catch (NoSuchFieldException e) {
				BellaMod.LOGGER.error("BellaMod: Field 'validators' not found in {}. Contact the author.",
						slotType.getClass().getName());
			} catch (Exception e) {
				BellaMod.LOGGER.error("BellaMod: Unexpected error updating slot " + id, e);
			}
		});

		BellaMod.LOGGER.info("BellaMod: Slot validator update complete.");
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
		public void onCurioUnequip(top.theillusivec4.curios.api.event.CurioUnequipEvent event) {
			event.setResult(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
		}

		@SubscribeEvent
		public void onItemToss(net.minecraftforge.event.entity.item.ItemTossEvent event) {
			event.getEntity().getItem().getCapability(
					top.theillusivec4.curios.api.CuriosCapability.ITEM).invalidate();
		}

		@SubscribeEvent
		public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
			if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
				CharacterDataManager.getInstance().getOrCreateData(player.getUUID());
				LOGGER.info("Loaded character data for player: {}", player.getName().getString());

				SyncAbilityTemplatesPacket.sendTo(player);
				LOGGER.info("Sent ability templates to player: {}", player.getName().getString());
				NetworkHandler.sendToClient(player, new SyncServerConfigPacket(
						ServerConfig.getInitialSkillPoints(), ServerConfig.getMaxPendingAbilities()));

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
			if (!(event.getEntity() instanceof ServerPlayer player))
				return;
			if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND)
				return;

			// Admin tool on trader → open admin panel
			if (event.getTarget() instanceof TraderEntity trader) {
				if (player.getMainHandItem().is(ModItems.ADMIN_TOOL.get()) && PermissionHandler.isAdmin(player)) {
					String nameRaw = trader.getCustomNameRaw();
					String name = nameRaw.isEmpty() ? trader.getTraderId() : nameRaw;
					NetworkHandler.sendToClient(player,
							new OpenNpcAdminPanelPacket(trader.getTraderId(), trader.getId(), name));
					event.setCanceled(true);
					event.setCancellationResult(InteractionResult.SUCCESS);
				}
				return;
			}

			// Player inspecting another player (existing behaviour)
			if (event.getTarget() instanceof Player targetPlayer && player.getMainHandItem().isEmpty()) {
				PlayerCharacterData targetData = CharacterDataManager.getInstance()
						.getOrCreateData(targetPlayer.getUUID());
				boolean isAdmin = PermissionHandler.canOpenAdminPanel(player);
				NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(targetData, isAdmin,
						CuriosSnapshotUtil.createSnapshot(targetPlayer)));
				event.setCanceled(true);
			}
		}

		@SubscribeEvent
		public void onRegisterCommands(RegisterCommandsEvent event) {
			AdminPanelCommand.register(event.getDispatcher());
			ResetCharacterCommand.register(event.getDispatcher());
			CurioNbtCommand.register(event.getDispatcher());
			TraderCommand.register(event.getDispatcher());
			BridgeTestCommand.register(event.getDispatcher());
		}
	}

	@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
	public static class ClientModEvents {
		@SubscribeEvent
		public static void onClientSetup(FMLClientSetupEvent event) {
			LOGGER.info("BellaMod client setup");
			event.enqueueWork(() -> {
				MenuScreens.register(
						ModMenuTypes.TRADER.get(),
						TraderScreen::new);
				MenuScreens.register(
						ModMenuTypes.TRADER_EDIT.get(),
						TraderEditScreen::new);
			});
		}

		@SubscribeEvent
		public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
			event.registerEntityRenderer(ModEntities.TRADER.get(), TraderRenderer::new);
		}

		@SubscribeEvent
		public static void onRegisterItemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
			event.register((stack, tintIndex) -> tintIndex == 0 ? 0x9933FF : -1, ModItems.ADMIN_TOOL.get());
		}
	}

	@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
	public static class ClientCuriosEvents {
		@SubscribeEvent
		public static void onCurioEquip(top.theillusivec4.curios.api.event.CurioEquipEvent event) {
			if (event.getEntity() instanceof net.minecraft.world.entity.player.Player player
					&& player.level().isClientSide()
					&& player == net.minecraft.client.Minecraft.getInstance().player) {
				ClientCharacterDataCache.refreshCuriosFromLocalPlayer();
			}
		}

		@SubscribeEvent
		public static void onCurioUnequip(top.theillusivec4.curios.api.event.CurioUnequipEvent event) {
			if (event.getEntity() instanceof net.minecraft.world.entity.player.Player player
					&& player.level().isClientSide()
					&& player == net.minecraft.client.Minecraft.getInstance().player) {
				ClientCharacterDataCache.refreshCuriosFromLocalPlayer();
			}
		}
	}
}