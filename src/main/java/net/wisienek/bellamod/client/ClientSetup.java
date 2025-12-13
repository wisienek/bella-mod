package net.wisienek.bellamod.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.wisienek.bellamod.BellaMod;

@Mod.EventBusSubscriber( modid = BellaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT )
public class ClientSetup {

	@SubscribeEvent
	public static void onClientSetup (FMLClientSetupEvent event) {
		BellaMod.LOGGER.info("BellaMod client setup complete");
	}

	@SubscribeEvent
	public static void onRegisterKeyMappings (RegisterKeyMappingsEvent event) {
		event.register(ModKeyBindings.OPEN_CHARACTER_SCREEN);
		BellaMod.LOGGER.info("Registered keybindings");
	}
}