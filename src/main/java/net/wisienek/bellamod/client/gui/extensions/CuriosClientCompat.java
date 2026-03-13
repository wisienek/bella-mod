package net.wisienek.bellamod.client.gui.extensions;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class CuriosClientCompat {

	public static final class CurioGroup {
		public final String identifier;
		public final List<ItemStack> stacks;

		public CurioGroup(String identifier, List<ItemStack> stacks) {
			this.identifier = identifier;
			this.stacks = stacks;
		}
	}

	public static final class CuriosView {
		public final boolean present;
		public final List<CurioGroup> groups;

		private CuriosView(boolean present, List<CurioGroup> groups) {
			this.present = present;
			this.groups = groups;
		}

		public static CuriosView absent() {
			return new CuriosView(false, List.of());
		}

		public static CuriosView of(List<CurioGroup> groups) {
			return new CuriosView(true, groups);
		}
	}

	private CuriosClientCompat() {
	}

	public static CuriosView readCurios(LivingEntity entity) {
		return CuriosApi.getCuriosInventory(entity)
				.resolve()
				.map(CuriosClientCompat::toView)
				.orElse(CuriosView.absent());
	}

	private static CuriosView toView(ICuriosItemHandler handler) {
		List<CurioGroup> groups = new ArrayList<>();
		Map<String, ICurioStacksHandler> curios = handler.getCurios();
		for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {
			String id = entry.getKey();
			ICurioStacksHandler stacksHandler = entry.getValue();

			if (stacksHandler == null)
				continue;

			IDynamicStackHandler stacks = stacksHandler.getStacks();
			int slots = stacks.getSlots();
			List<ItemStack> items = new ArrayList<>(slots);

			for (int i = 0; i < slots; i++) {
				ItemStack stack = stacks.getStackInSlot(i);
				items.add(stack == null ? ItemStack.EMPTY : stack);
			}
			groups.add(new CurioGroup(id, items));
		}
		groups.sort(Comparator.comparing(g -> g.identifier));
		return CuriosView.of(groups);
	}
}
