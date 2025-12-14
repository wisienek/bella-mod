package net.wisienek.bellamod.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.wisienek.bellamod.client.inventory.BellaInventoryTab;

import java.util.ArrayList;
import java.util.List;

public class BellaInventoryMenu extends InventoryMenu {

	private BellaInventoryTab activeTab = BellaInventoryTab.INVENTORY;
	private final List<TabFilteredSlot> wrappedSlots = new ArrayList<>();

	public BellaInventoryMenu (Inventory inv, boolean local, Player player) {
		super(inv, local, player);

		// Wrap ALL slots
		for ( int i = 0; i < this.slots.size(); i++ ) {
			Slot original = this.slots.get(i);

			TabFilteredSlot wrapped = new TabFilteredSlot(original, () -> activeTab == BellaInventoryTab.INVENTORY);

			this.slots.set(i, wrapped);
			wrappedSlots.add(wrapped);
		}
	}

	public BellaInventoryTab getActiveTab () {
		return activeTab;
	}

	public void setActiveTab (BellaInventoryTab tab) {
		this.activeTab = tab;
	}
}
