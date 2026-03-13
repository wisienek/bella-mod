package net.wisienek.bellamod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTab;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTabButton;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;

@Mod.EventBusSubscriber(modid = BellaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class InventoryScreenHandler {

	@SubscribeEvent
	public static void onScreenInit(ScreenEvent.Init.Post event) {
		if (!(event.getScreen() instanceof InventoryScreen screen))
			return;

		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && isViewingOwnInventory(screen, mc.player)) {
			ClientCharacterDataCache.refreshCuriosFromLocalPlayer();
		}

		int right = screen.getGuiLeft() + screen.getXSize();
		int baseY = screen.getGuiTop() - 21;
		int buttonGap = 3;
		int totalButtonWidth = (InventoryTopTabButton.SIZE * 3) + (buttonGap * 2);
		int x0 = right - totalButtonWidth - 4;

		int invY = baseY + 1;

		InventoryTopTabButton inv = new InventoryTopTabButton(x0, invY, InventoryTopTab.INVENTORY,
				Component.translatable("bellamod.character.tab.inventory"),
				() -> {
				}, new ItemStack(Items.CHEST));
		inv.setSelected(true);
		event.addListener(inv);

		x0 += InventoryTopTabButton.SIZE + buttonGap;

		InventoryTopTabButton profile = new InventoryTopTabButton(x0, baseY,
				InventoryTopTab.PROFILE,
				Component.translatable("bellamod.character.tab.profile"),
				() -> {
					Minecraft inst = Minecraft.getInstance();
					if (inst.player != null) {
						ClientCharacterDataCache.ensureDataLoaded(
								() -> {
									if (CharacterCreatorScreen.shouldShowCreator()) {
										inst.setScreen(new CharacterCreatorScreen());
									} else {
										inst.setScreen(new TabbedCharacterScreen(InventoryTopTab.PROFILE));
									}
								},
								() -> {
									NetworkHandler.INSTANCE.sendToServer(new RequestCharacterDataPacket());
								});
					}
				}, new ItemStack(Items.BOOK));
		profile.setHeight(InventoryTopTabButton.SIZE - 2);
		event.addListener(profile);

		x0 += InventoryTopTabButton.SIZE + buttonGap;

		InventoryTopTabButton stats = new InventoryTopTabButton(x0, baseY,
				InventoryTopTab.STATS,
				Component.translatable("bellamod.character.tab.stats"),
				() -> {
					Minecraft inst = Minecraft.getInstance();
					if (inst.player != null) {
						ClientCharacterDataCache.ensureDataLoaded(
								() -> {
									if (CharacterCreatorScreen.shouldShowCreator()) {
										inst.setScreen(new CharacterCreatorScreen());
									} else {
										inst.setScreen(new TabbedCharacterScreen(InventoryTopTab.STATS));
									}
								},
								() -> {
									NetworkHandler.INSTANCE.sendToServer(new RequestCharacterDataPacket());
								});
					}
				}, new ItemStack(Items.NETHER_STAR));
		stats.setHeight(InventoryTopTabButton.SIZE - 2);
		event.addListener(stats);
	}

	private static boolean isViewingOwnInventory(InventoryScreen screen,
			net.minecraft.world.entity.player.Player localPlayer) {
		var menu = screen.getMenu();
		if (!(menu instanceof net.minecraft.world.inventory.InventoryMenu))
			return false;
		for (int i = 0; i < menu.slots.size(); i++) {
			var slot = menu.getSlot(i);
			if (slot.container == localPlayer.getInventory())
				return true;
		}
		return false;
	}
}
