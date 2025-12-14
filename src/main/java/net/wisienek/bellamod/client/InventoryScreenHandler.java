package net.wisienek.bellamod.client;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.client.gui.InventoryCharacterButton;

@Mod.EventBusSubscriber( modid = BellaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT )
public class InventoryScreenHandler {

	@SubscribeEvent
	public static void onScreenInit (ScreenEvent.Init.Post event) {
		if ( event.getScreen() instanceof InventoryScreen screen ) {
			int x = screen.getGuiLeft() + 126;
			int y = screen.getGuiTop() + 61;

			event.addListener(new InventoryCharacterButton(x, y));

			BellaMod.LOGGER.debug("Added character button to inventory screen");
		}
	}
}