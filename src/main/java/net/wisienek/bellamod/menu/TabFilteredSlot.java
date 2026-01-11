package net.wisienek.bellamod.menu;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

import javax.annotation.Nonnull;

public class TabFilteredSlot extends Slot {

	private final BooleanSupplier enabled;

	public TabFilteredSlot (Slot original, BooleanSupplier enabled) {
		super(original.container, original.index, original.x, original.y);
		this.enabled = enabled;
	}

	@Override
	public boolean mayPickup (@Nonnull Player player) {
		return enabled.getAsBoolean() && super.mayPickup(player);
	}

	@Override
	public boolean mayPlace (@Nonnull ItemStack stack) {
		return enabled.getAsBoolean() && super.mayPlace(stack);
	}

	@Override
	public boolean isActive () {
		return enabled.getAsBoolean();
	}
}
