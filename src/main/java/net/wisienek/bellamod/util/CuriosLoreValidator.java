package net.wisienek.bellamod.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.wisienek.bellamod.BellaMod;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;
import java.util.Map;

public class CuriosLoreValidator {

	private static final String SLOT_MARKER = "[slot";

	private static final Map<String, List<String>> SLOT_KEYWORDS = Map.ofEntries(
			Map.entry("helm", List.of("Helm", "Hełm", "Head")),
			Map.entry("gorget", List.of("Gorget", "Obojczyk", "Neck")),
			Map.entry("pauldron", List.of("Pauldron", "Naramiennik", "Shoulder")),
			Map.entry("bracer", List.of("Bracer", "Karwasz", "Bracelet")),
			Map.entry("gloves", List.of("Gloves", "Rękawice", "Hands")),
			Map.entry("cuirass", List.of("Cuirass", "Kirys", "Chest", "Body")),
			Map.entry("tassets", List.of("Tassets", "Bigwanty", "Legs")),
			Map.entry("boots_extra", List.of("Boots", "Buty", "Feet")),
			Map.entry("back", List.of("Back", "Plecy", "Cloak")),
			Map.entry("belt", List.of("Belt", "Pas", "Waist")),
			Map.entry("ring", List.of("Ring", "Pierścień")),
			Map.entry("amulet", List.of("Amulet", "Charm", "Necklace", "Talisman")),
			Map.entry("dagger", List.of("Dagger", "Sztylet", "Knife")),
			Map.entry("backpack", List.of("Backpack", "Plecak", "Bag")));

	public static void register() {
		BellaMod.LOGGER.info("Registering Curios lore-based slot validator 'bellamod:lore_slot'");

		CuriosApi.registerCurioPredicate(
				new ResourceLocation("bellamod", "lore_slot"),
				slotResult -> {
					ItemStack stack = slotResult.stack();
					if (stack.isEmpty())
						return true;

					String slotId = slotResult.slotContext().identifier();
					int index = slotResult.slotContext().index();

					boolean isAlreadyInSlot = false;
					try {
						var inventoryOpt = CuriosApi.getCuriosInventory(slotResult.slotContext().entity());

						isAlreadyInSlot = inventoryOpt
								.map(handler -> {
									var handlerOpt = handler.getStacksHandler(slotId);
									return handlerOpt.map(stacksHandler -> {
										ItemStack inSlot = stacksHandler.getStacks().getStackInSlot(index);
										boolean refMatch = inSlot == stack;
										boolean nbtMatch = !inSlot.isEmpty() && isSameItemAndNbt(inSlot, stack);
										return !inSlot.isEmpty() && (refMatch || nbtMatch);
									}).orElse(false);
								})
								.orElse(false);
					} catch (Exception e) {
						BellaMod.LOGGER.warn("[CURIO-DIAG] Exception during slot check: {}", e.getMessage());
					}

					if (isAlreadyInSlot) {
						return true;
					}

					return canItemFitInSlot(stack, slotId);
				});
	}

	private static boolean canItemFitInSlot(ItemStack stack, String slotId) {
		CompoundTag display = stack.getTagElement("display");

		if (display == null || !display.contains("Lore", 9)) {
			return false;
		}

		ListTag loreList = display.getList("Lore", 8);
		List<String> keywords = SLOT_KEYWORDS.getOrDefault(slotId, List.of());

		for (int i = 0; i < loreList.size(); i++) {
			String raw = extractText(loreList.getString(i));
			String line = normalize(raw);

			if (!line.contains(SLOT_MARKER) && !line.contains("[slot]"))
				continue;

			if (line.contains(slotId.toLowerCase()))
				return true;

			for (String keyword : keywords) {
				if (line.contains(keyword.toLowerCase()))
					return true;
			}
		}

		return false;
	}

	private static boolean isSameItemAndNbt(ItemStack a, ItemStack b) {
		if (a.isEmpty() && b.isEmpty())
			return true;
		if (a.isEmpty() || b.isEmpty())
			return false;
		if (!a.is(b.getItem()))
			return false;

		CompoundTag tagA = a.getTag();
		CompoundTag tagB = b.getTag();
		if (tagA == null && tagB == null)
			return true;
		if (tagA == null || tagB == null)
			return false;
		return tagA.equals(tagB);
	}

	public static boolean hasAnySlotLore(ItemStack stack) {
		CompoundTag display = stack.getTagElement("display");
		if (display == null || !display.contains("Lore", Tag.TAG_LIST))
			return false;

		ListTag lore = display.getList("Lore", Tag.TAG_STRING);
		for (int i = 0; i < lore.size(); i++) {
			String raw = lore.getString(i); // RAW before extractText
			String extracted = extractText(raw);
			String normalized = normalize(extracted);
			if (normalized.contains(SLOT_MARKER) || normalized.contains("[slot]"))
				return true;
		}
		return false;
	}

	private static String extractText(String jsonOrPlain) {
		if (jsonOrPlain == null)
			return "";
		try {
			Component comp = Component.Serializer.fromJson(jsonOrPlain);
			if (comp != null)
				return comp.getString();
		} catch (Exception ignored) {
		}
		return jsonOrPlain;
	}

	private static String normalize(String text) {
		if (text == null)
			return "";
		return text
				.replaceAll("(?i)§.", "")
				.replaceAll("[\\{\\}\"']", "")
				.toLowerCase();
	}
}