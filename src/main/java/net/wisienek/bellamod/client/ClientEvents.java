package net.wisienek.bellamod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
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
import net.wisienek.bellamod.network.packets.PlaceTraderFromShardPacket;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;
import net.wisienek.bellamod.trader.TraderShardUtil;

@Mod.EventBusSubscriber(modid = BellaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientEvents {

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.END) {
			UiPanelProbe.tick();
		}
	}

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
		if (event.getHand() != InteractionHand.MAIN_HAND)
			return;

		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null)
			return;

		if (TraderShardUtil.isTraderShard(player.getMainHandItem())) {
			event.setCanceled(true);
			NetworkHandler.sendToServer(new PlaceTraderFromShardPacket(event.getPos()));
			return;
		}

		if (player.getMainHandItem().is(ModItems.ADMIN_TOOL.get())) {
			event.setCanceled(true);
			mc.setScreen(new CreateNpcScreen(event.getPos()));
		}
	}
}
