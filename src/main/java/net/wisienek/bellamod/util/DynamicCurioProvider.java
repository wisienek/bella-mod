package net.wisienek.bellamod.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.wisienek.bellamod.BellaMod;
import org.jetbrains.annotations.NotNull;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;

@Mod.EventBusSubscriber(modid = BellaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DynamicCurioProvider implements ICapabilityProvider {

	private final ItemStack stack;
	private final LazyOptional<ICurio> capability;

	public DynamicCurioProvider(ItemStack stack) {
		this.stack = stack;
		this.capability = LazyOptional.of(() -> new ICurio() {
			@Override
			public ItemStack getStack() {
				return stack;
			}

			@Override
			public boolean canEquip(SlotContext slotContext) {
				return true;
			}

			@Override
			public boolean canEquipFromUse(SlotContext slotContext) {
				return true;
			}

			@Override
			public boolean canUnequip(SlotContext slotContext) {
				return true;
			}
		});
	}

	@Override
	public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, net.minecraft.core.Direction side) {
		return capability.cast();
	}

	@SubscribeEvent
	public static void onAttachCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
		ItemStack stack = event.getObject();
		if (CuriosLoreValidator.hasAnySlotLore(stack)) {
			event.addCapability(new ResourceLocation(BellaMod.MOD_ID, "dynamic_curio"),
					new DynamicCurioProvider(stack));
		}
	}
}