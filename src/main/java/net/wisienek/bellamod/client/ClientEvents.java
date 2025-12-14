package net.wisienek.bellamod.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.client.gui.CharacterScreen;

@Mod.EventBusSubscriber( modid = BellaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT )
public class ClientEvents {

	@SubscribeEvent
	public static void onKeyInput (InputEvent.Key event) {
		if ( ModKeyBindings.OPEN_CHARACTER_SCREEN.consumeClick() ) {
			Minecraft.getInstance().setScreen(new CharacterScreen());
		}
	}
}
