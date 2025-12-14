package net.wisienek.bellamod.client.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum CharacterTab {
	INVENTORY(0, Items.CHEST, "bellamod.tab.inventory"),
	PROFILE(1, Items.WRITABLE_BOOK, "bellamod.tab.profile"),
	STATS(2, Items.DIAMOND_SWORD, "bellamod.tab.stats");

	private final int index;
	private final ItemStack icon;
	private final Component name;

	CharacterTab (int index, net.minecraft.world.level.ItemLike item, String translationKey) {
		this.index = index;
		this.icon = new ItemStack(item);
		this.name = Component.translatable(translationKey);
	}

	public int getIndex () {
		return index;
	}

	public ItemStack getIcon () {
		return icon;
	}

	public Component getName () {
		return name;
	}

	public static CharacterTab fromIndex (int index) {
		for ( CharacterTab tab : values() ) {
			if ( tab.index == index ) {
				return tab;
			}
		}
		return INVENTORY;
	}
}