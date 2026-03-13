package net.wisienek.bellamod.client.gui.extensions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.wisienek.bellamod.BellaMod;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class CuriosLayout {

	public enum Zone {
		LEFT,
		RIGHT,
		BOTTOM,
		OVERFLOW
	}

	public record Entry(Zone zone, int order) {
	}

	private static Map<String, Entry> cachedLayout;
	private static int cachedLeftColumns = 2;
	private static int cachedRightColumns = 2;
	private static Map<String, Entry> serverLayout;
	private static int serverLeftColumns = 0;
	private static int serverRightColumns = 0;

	private CuriosLayout() {
	}

	public static void setServerLayout(CompoundTag tag) {
		if (tag == null || tag.isEmpty()) {
			clearServerLayout();
			return;
		}
		serverLeftColumns = clampColumns(tag.getInt("LeftColumns"));
		serverRightColumns = clampColumns(tag.getInt("RightColumns"));
		Map<String, Entry> map = new HashMap<>(defaultLayout());
		ListTag slots = tag.getList("Slots", Tag.TAG_COMPOUND);
		for (int i = 0; i < slots.size(); i++) {
			CompoundTag slot = slots.getCompound(i);
			String id = slot.getString("Id");
			Zone zone = parseZone(slot.getString("Zone"));
			int order = slot.getInt("Order");
			map.put(id, new Entry(zone, order));
		}
		serverLayout = Collections.unmodifiableMap(map);
	}

	public static void clearServerLayout() {
		serverLayout = null;
		serverLeftColumns = 0;
		serverRightColumns = 0;
	}

	public static Map<String, Entry> getLayout() {
		if (serverLayout != null) {
			return serverLayout;
		}
		if (cachedLayout == null) {
			load();
		}
		return cachedLayout;
	}

	public static int getLeftColumns() {
		if (serverLayout != null && serverLeftColumns >= MIN_COLUMNS) {
			return serverLeftColumns;
		}
		if (cachedLayout == null) {
			load();
		}
		return cachedLeftColumns;
	}

	public static int getRightColumns() {
		if (serverLayout != null && serverRightColumns >= MIN_COLUMNS) {
			return serverRightColumns;
		}
		if (cachedLayout == null) {
			load();
		}
		return cachedRightColumns;
	}

	private static final int MIN_COLUMNS = 2;
	private static final int MAX_COLUMNS = 4;

	private static void load() {
		cachedLayout = new HashMap<>(defaultLayout());
		cachedLeftColumns = 2;
		cachedRightColumns = 2;
		ResourceLocation location = new ResourceLocation(BellaMod.MOD_ID, "curios_layout.json");
		try {
			Optional<Resource> resourceOpt = Minecraft.getInstance().getResourceManager().getResource(location);
			if (resourceOpt.isPresent()) {
				try (BufferedReader reader = new BufferedReader(
						new InputStreamReader(resourceOpt.get().open(), StandardCharsets.UTF_8))) {
					JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
					cachedLeftColumns = clampColumns(GsonHelper.getAsInt(root, "leftColumns", 2));
					cachedRightColumns = clampColumns(GsonHelper.getAsInt(root, "rightColumns", 2));
					JsonObject slots = root.has("slots") && root.get("slots").isJsonObject()
							? root.getAsJsonObject("slots")
							: new JsonObject();
					for (Map.Entry<String, JsonElement> entry : slots.entrySet()) {
						if (!entry.getValue().isJsonObject()) {
							continue;
						}
						JsonObject value = entry.getValue().getAsJsonObject();
						String zoneRaw = GsonHelper.getAsString(value, "zone", "overflow");
						int order = GsonHelper.getAsInt(value, "order", 0);
						Zone zone = parseZone(zoneRaw);
						cachedLayout.put(entry.getKey(), new Entry(zone, order));
					}
				}
			}
		} catch (IOException e) {
			BellaMod.LOGGER.warn("Failed to load curios layout resource: {}", e.getMessage());
		}
		cachedLayout = Collections.unmodifiableMap(cachedLayout);
	}

	private static int clampColumns(int v) {
		return Math.max(MIN_COLUMNS, Math.min(MAX_COLUMNS, v));
	}

	private static Zone parseZone(String zone) {
		try {
			return Zone.valueOf(zone.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ignored) {
			return Zone.OVERFLOW;
		}
	}

	private static Map<String, Entry> defaultLayout() {
		Map<String, Entry> defaults = new HashMap<>();
		defaults.put("helm", new Entry(Zone.LEFT, 0));
		defaults.put("gorget", new Entry(Zone.RIGHT, 0));
		defaults.put("pauldron", new Entry(Zone.LEFT, 1));
		defaults.put("bracer", new Entry(Zone.RIGHT, 1));
		defaults.put("tassets", new Entry(Zone.LEFT, 2));
		defaults.put("belt", new Entry(Zone.BOTTOM, 0));
		defaults.put("ring", new Entry(Zone.BOTTOM, 1));
		defaults.put("amulet", new Entry(Zone.BOTTOM, 2));
		defaults.put("dagger", new Entry(Zone.BOTTOM, 3));
		defaults.put("cuirass", new Entry(Zone.BOTTOM, 4));
		defaults.put("backpack", new Entry(Zone.BOTTOM, 5));
		defaults.put("back", new Entry(Zone.BOTTOM, 6));
		defaults.put("boots_extra", new Entry(Zone.BOTTOM, 7));
		defaults.put("gloves", new Entry(Zone.BOTTOM, 8));
		return defaults;
	}
}
