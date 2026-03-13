package net.wisienek.bellamod.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.LinkedHashMap;
import java.util.Map;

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
			ICuriosItemHandler handler = CuriosApi.getCuriosInventory(entity).resolve().orElse(null);
			if (handler == null) {
				return root;
			}

			Map<String, ItemStack[]> slotStacks = readStacks(handler);
			if (slotStacks.isEmpty()) {
				slotStacks = buildDefaultSlots();
			}

			ListTag groups = new ListTag();
			for (Map.Entry<String, ItemStack[]> entry : slotStacks.entrySet()) {
				String slotId = entry.getKey();
				ItemStack[] stacks = entry.getValue();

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

	private static Map<String, ItemStack[]> readStacks(ICuriosItemHandler handler) {
		Map<String, ItemStack[]> result = new LinkedHashMap<>();
		try {
			Map<String, ICurioStacksHandler> curios = handler.getCurios();
			for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {
				String slotId = entry.getKey();
				ICurioStacksHandler stacksHandler = entry.getValue();
				if (stacksHandler == null)
					continue;
				IDynamicStackHandler stacks = stacksHandler.getStacks();
				int size = Math.max(1, stacks.getSlots());
				ItemStack[] arr = new ItemStack[size];
				for (int i = 0; i < size; i++) {
					ItemStack stack = stacks.getStackInSlot(i);
					arr[i] = stack == null ? ItemStack.EMPTY : stack;
				}
				result.put(slotId, arr);
			}
		} catch (Exception ignored) {
		}
		return result;
	}

	private static Map<String, ItemStack[]> buildDefaultSlots() {
		Map<String, ItemStack[]> sizes = new LinkedHashMap<>();
		sizes.put("helm", new ItemStack[4]);
		sizes.put("gorget", new ItemStack[4]);
		sizes.put("pauldron", new ItemStack[4]);
		sizes.put("bracer", new ItemStack[4]);
		sizes.put("gloves", new ItemStack[4]);
		sizes.put("cuirass", new ItemStack[4]);
		sizes.put("tassets", new ItemStack[4]);
		sizes.put("boots_extra", new ItemStack[4]);
		sizes.put("back", new ItemStack[1]);
		sizes.put("belt", new ItemStack[1]);
		sizes.put("ring", new ItemStack[1]);
		sizes.put("amulet", new ItemStack[1]);
		sizes.put("dagger", new ItemStack[1]);
		sizes.put("backpack", new ItemStack[1]);
		for (Map.Entry<String, ItemStack[]> entry : sizes.entrySet()) {
			ItemStack[] arr = entry.getValue();
			for (int i = 0; i < arr.length; i++) {
				arr[i] = ItemStack.EMPTY;
			}
		}
		return sizes;
	}
}
