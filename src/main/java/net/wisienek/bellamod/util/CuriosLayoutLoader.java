package net.wisienek.bellamod.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.wisienek.bellamod.BellaMod;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

public final class CuriosLayoutLoader {

	private static final int MIN_COLUMNS = 2;
	private static final int MAX_COLUMNS = 4;

	private CuriosLayoutLoader() {
	}

	public static Optional<CompoundTag> loadFromServer(ResourceManager resourceManager) {
		ResourceLocation location = new ResourceLocation(BellaMod.MOD_ID, "curios_layout.json");
		try {
			Optional<Resource> resourceOpt = resourceManager.getResource(location);
			if (resourceOpt.isEmpty()) {
				return Optional.empty();
			}
			try (BufferedReader reader = new BufferedReader(
					new InputStreamReader(resourceOpt.get().open(), StandardCharsets.UTF_8))) {
				JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
				int leftColumns = clampColumns(GsonHelper.getAsInt(root, "leftColumns", 2));
				int rightColumns = clampColumns(GsonHelper.getAsInt(root, "rightColumns", 2));
				CompoundTag out = new CompoundTag();
				out.putInt("LeftColumns", leftColumns);
				out.putInt("RightColumns", rightColumns);
				ListTag slots = new ListTag();
				if (root.has("slots") && root.get("slots").isJsonObject()) {
					JsonObject slotsObj = root.getAsJsonObject("slots");
					for (java.util.Map.Entry<String, JsonElement> entry : slotsObj.entrySet()) {
						if (!entry.getValue().isJsonObject())
							continue;
						JsonObject value = entry.getValue().getAsJsonObject();
						String zoneRaw = GsonHelper.getAsString(value, "zone", "overflow");
						int order = GsonHelper.getAsInt(value, "order", 0);
						CompoundTag slotTag = new CompoundTag();
						slotTag.putString("Id", entry.getKey());
						slotTag.putString("Zone", zoneRaw.toUpperCase(Locale.ROOT));
						slotTag.putInt("Order", order);
						slots.add(slotTag);
					}
				}
				out.put("Slots", slots);
				return Optional.of(out);
			}
		} catch (IOException e) {
			BellaMod.LOGGER.warn("Failed to load curios layout from server: {}", e.getMessage());
			return Optional.empty();
		}
	}

	private static int clampColumns(int v) {
		return Math.max(MIN_COLUMNS, Math.min(MAX_COLUMNS, v));
	}
}
