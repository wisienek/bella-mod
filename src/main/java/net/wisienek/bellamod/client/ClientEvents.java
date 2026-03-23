package net.wisienek.bellamod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTab;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.client.gui.screens.CreateNpcScreen;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import net.wisienek.bellamod.item.ModItems;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;

@Mod.EventBusSubscriber(modid = BellaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientEvents {

	@SubscribeEvent
	public static void onKeyInput(InputEvent.Key event) {
		if (ModKeyBindings.OPEN_CHARACTER_SCREEN.consumeClick()) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null)
				return;

			ClientCharacterDataCache.ensureDataLoaded(
					() -> {
						if (CharacterCreatorScreen.shouldShowCreator()) {
							mc.setScreen(new CharacterCreatorScreen());
						} else {
							mc.setScreen(new TabbedCharacterScreen(InventoryTopTab.PROFILE));
						}
					},
					() -> {
						NetworkHandler.INSTANCE.sendToServer(new RequestCharacterDataPacket());
					});
		}
	}

	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!(event.getEntity() instanceof LocalPlayer player))
			return;
		if (!player.getMainHandItem().is(ModItems.ADMIN_TOOL.get()))
			return;

		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null)
			return;

		event.setCanceled(true);
		mc.setScreen(new CreateNpcScreen(event.getPos()));
	}
}
