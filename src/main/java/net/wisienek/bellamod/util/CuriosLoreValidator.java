package net.wisienek.bellamod.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import net.wisienek.bellamod.BellaMod;
import top.theillusivec4.curios.api.CuriosApi;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class CuriosLoreValidator {

	private static final String SLOT_MARKER = "[slot";

	private static Map<String, List<String>> cachedKeywords;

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
		List<String> keywords = keywords().getOrDefault(slotId, List.of());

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

	private static Map<String, List<String>> keywords() {
		if (cachedKeywords == null) {
			cachedKeywords = loadKeywords();
		}
		return cachedKeywords;
	}

	private static Map<String, List<String>> loadKeywords() {
		Map<String, List<String>> result = new HashMap<>(defaultKeywords());
		Optional<JsonObject> fromResources = readKeywordsResource();
		if (fromResources.isEmpty()) {
			return result;
		}

		JsonObject root = fromResources.get();
		for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
			JsonElement value = entry.getValue();
			if (!value.isJsonArray()) {
				continue;
			}
			JsonArray array = value.getAsJsonArray();
			List<String> keywords = new ArrayList<>();
			for (JsonElement element : array) {
				if (element.isJsonNull()) {
					continue;
				}
				keywords.add(element.getAsString());
			}
			if (!keywords.isEmpty()) {
				result.put(entry.getKey(), keywords);
			}
		}
		return result;
	}

	private static Optional<JsonObject> readKeywordsResource() {
		ResourceLocation location = new ResourceLocation(BellaMod.MOD_ID, "curios_keywords.json");
		try {
			if (ServerLifecycleHooks.getCurrentServer() != null) {
				Optional<Resource> serverResource = ServerLifecycleHooks.getCurrentServer()
						.getResourceManager()
						.getResource(location);
				if (serverResource.isPresent()) {
					try (BufferedReader reader = new BufferedReader(
							new InputStreamReader(serverResource.get().open(), StandardCharsets.UTF_8))) {
						return Optional.of(JsonParser.parseReader(reader).getAsJsonObject());
					}
				}
			}
		} catch (IOException e) {
			BellaMod.LOGGER.warn("Failed to load curios keywords from server resources: {}", e.getMessage());
		}

		try (InputStream stream = CuriosLoreValidator.class
				.getResourceAsStream("/data/" + location.getNamespace() + "/" + location.getPath())) {
			if (stream == null) {
				return Optional.empty();
			}
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
				return Optional.of(JsonParser.parseReader(reader).getAsJsonObject());
			}
		} catch (IOException e) {
			BellaMod.LOGGER.warn("Failed to load curios keywords from classpath: {}", e.getMessage());
		}
		return Optional.empty();
	}

	private static Map<String, List<String>> defaultKeywords() {
		Map<String, List<String>> defaults = new HashMap<>();
		defaults.put("helm", List.of("Helm", "Hełm", "Head"));
		defaults.put("gorget", List.of("Gorget", "Obojczyk", "Neck"));
		defaults.put("pauldron", List.of("Pauldron", "Naramiennik", "Shoulder"));
		defaults.put("bracer", List.of("Bracer", "Karwasz", "Bracelet"));
		defaults.put("gloves", List.of("Gloves", "Rękawice", "Hands"));
		defaults.put("cuirass", List.of("Cuirass", "Kirys", "Chest", "Body"));
		defaults.put("tassets", List.of("Tassets", "Bigwanty", "Legs"));
		defaults.put("boots_extra", List.of("Boots", "Buty", "Feet"));
		defaults.put("back", List.of("Back", "Plecy", "Cloak"));
		defaults.put("belt", List.of("Belt", "Pas", "Waist"));
		defaults.put("ring", List.of("Ring", "Pierścień"));
		defaults.put("amulet", List.of("Amulet", "Charm", "Necklace", "Talisman"));
		defaults.put("dagger", List.of("Dagger", "Sztylet", "Knife"));
		defaults.put("backpack", List.of("Backpack", "Plecak", "Bag"));
		return defaults;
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