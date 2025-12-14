package net.wisienek.bellamod.client.gui;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.*;

public final class CuriosClientCompat {

	public static final class CurioGroup {
		public final String identifier;
		public final List<ItemStack> stacks;

		public CurioGroup (String identifier, List<ItemStack> stacks) {
			this.identifier = identifier;
			this.stacks = stacks;
		}
	}

	public static final class CuriosView {
		public final boolean present;
		public final List<CurioGroup> groups;

		private CuriosView (boolean present, List<CurioGroup> groups) {
			this.present = present;
			this.groups = groups;
		}

		public static CuriosView absent () {
			return new CuriosView(false, List.of());
		}

		public static CuriosView of (List<CurioGroup> groups) {
			return new CuriosView(true, groups);
		}
	}

	private CuriosClientCompat () { }

	@SuppressWarnings( { "rawtypes" } )
	public static CuriosView readCurios (LivingEntity entity) {
		try {
			Class<?> curiosApi = Class.forName("top.theillusivec4.curios.api.CuriosApi");
			Method getCuriosInventory = curiosApi.getMethod("getCuriosInventory", LivingEntity.class);

			Object optional = getCuriosInventory.invoke(null, entity);
			if ( !( optional instanceof Optional<?> opt ) || opt.isEmpty() ) {
				return CuriosView.absent();
			}

			Object curiosHandler = opt.get();

			Method getCurios = curiosHandler.getClass().getMethod("getCurios");
			Map curiosMap = (Map) getCurios.invoke(curiosHandler);

			List<CurioGroup> groups = new ArrayList<>();

			for ( Object entryObj : curiosMap.entrySet() ) {
				Map.Entry entry = (Map.Entry) entryObj;
				String id = String.valueOf(entry.getKey());
				Object stackHandler = entry.getValue();
				if ( stackHandler == null ) continue;

				// ICurioStackHandler#getStacks() -> returns IItemHandler-like
				Method getStacks = stackHandler.getClass().getMethod("getStacks");
				Object stacksHandler = getStacks.invoke(stackHandler);

				Method getSlots = stacksHandler.getClass().getMethod("getSlots");
				int slots = (int) getSlots.invoke(stacksHandler);

				Method getStackInSlot = stacksHandler.getClass().getMethod("getStackInSlot", int.class);

				List<ItemStack> stacks = new ArrayList<>();
				for ( int i = 0; i < slots; i++ ) {
					Object is = getStackInSlot.invoke(stacksHandler, i);
					stacks.add(is instanceof ItemStack s ? s : ItemStack.EMPTY);
				}

				groups.add(new CurioGroup(id, stacks));
			}

			groups.sort(Comparator.comparing(g -> g.identifier));
			return CuriosView.of(groups);

		} catch ( Throwable ignored ) {
			return CuriosView.absent();
		}
	}
}
