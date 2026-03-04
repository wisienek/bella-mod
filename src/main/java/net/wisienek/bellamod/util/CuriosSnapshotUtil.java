package net.wisienek.bellamod.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class CuriosSnapshotUtil {

	private CuriosSnapshotUtil() {
	}

	public static CompoundTag createSnapshot(LivingEntity entity) {
		CompoundTag root = new CompoundTag();
		root.putBoolean("Present", false);
		root.put("Groups", new ListTag());

		if (entity == null) {
			return root;
		}

		try {
			LazyOptional<ICuriosItemHandler> lazyHandler = CuriosApi.getCuriosInventory(entity);
			ICuriosItemHandler handler = lazyHandler.resolve().orElse(null);
			if (handler == null) {
				return root;
			}

			Map<String, Integer> slotSizes = buildSlotSizeMap();

			ListTag groups = new ListTag();
			for (Map.Entry<String, Integer> entry : slotSizes.entrySet()) {
				String slotId = entry.getKey();
				int expectedSlots = entry.getValue();

				ItemStack[] stacks = new ItemStack[expectedSlots];
				for (int i = 0; i < expectedSlots; i++) {
					stacks[i] = ItemStack.EMPTY;
				}

				Optional<ICurioStacksHandler> maybeStacks = handler.getStacksHandler(slotId);
				if (maybeStacks.isPresent()) {
					ICurioStacksHandler stackHandler = maybeStacks.get();
				IDynamicStackHandler stacksHandler = stackHandler.getStacks();
				int available = Math.min(expectedSlots, stacksHandler.getSlots());
					for (int i = 0; i < available; i++) {
					ItemStack stack = stacksHandler.getStackInSlot(i);
						stacks[i] = stack == null ? ItemStack.EMPTY : stack;
					}
				}

				ListTag items = new ListTag();
				for (int i = 0; i < stacks.length; i++) {
					CompoundTag itemEntry = new CompoundTag();
					itemEntry.putInt("Slot", i);
					itemEntry.put("Stack", stacks[i].save(new CompoundTag()));
					items.add(itemEntry);
				}

				CompoundTag group = new CompoundTag();
				group.putString("Id", slotId);
				group.put("Items", items);
				groups.add(group);
			}

			root.putBoolean("Present", true);
			root.put("Groups", groups);
			return root;
		} catch (Throwable ignored) {
			return root;
		}
	}

	private static Map<String, Integer> buildSlotSizeMap() {
		Map<String, Integer> sizes = new LinkedHashMap<>();
		sizes.put("helm", 4);
		sizes.put("gorget", 4);
		sizes.put("pauldron", 4);
		sizes.put("bracer", 4);
		sizes.put("gloves", 4);
		sizes.put("cuirass", 4);
		sizes.put("tassets", 4);
		sizes.put("boots_extra", 4);
		sizes.put("belt", 1);
		sizes.put("ring", 1);
		sizes.put("amulet", 1);
		sizes.put("dagger", 1);
		sizes.put("backpack", 1);
		return sizes;
	}
}
