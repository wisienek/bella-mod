package net.wisienek.bellamod.trader;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.wisienek.bellamod.BellaMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class TraderOfferManager {

    private static TraderOfferManager instance;

    private final Map<String, List<TraderOffer>> offers = new ConcurrentHashMap<>();
    private Path configDir;

    private TraderOfferManager() {
    }

    public static TraderOfferManager getInstance() {
        if (instance == null) {
            instance = new TraderOfferManager();
        }
        return instance;
    }

    public void initialize(Path serverConfigDir) {
        configDir = serverConfigDir.resolve("bellamod").resolve("traders");
        try {
            Files.createDirectories(configDir);
        } catch (IOException ignored) {
        }
        loadAll();
    }

    public List<TraderOffer> getOffers(String traderId) {
        return offers.getOrDefault(traderId, Collections.emptyList());
    }

    public List<TraderOffer> getEnabledOffers(String traderId) {
        return getOffers(traderId).stream()
                .filter(o -> o.isEnabled() && o.hasOutput())
                .toList();
    }

    public void setOffers(String traderId, List<TraderOffer> offerList) {
        offers.put(traderId, offerList);
        save(traderId, offerList);
    }

    public void addOffer(String traderId, TraderOffer offer) {
        List<TraderOffer> list = new ArrayList<>(offers.getOrDefault(traderId, Collections.emptyList()));
        list.add(offer);
        setOffers(traderId, list);
    }

    public void clearOffers(String traderId) {
        offers.put(traderId, new ArrayList<>());
        save(traderId, Collections.emptyList());
    }

    public void deleteOffers(String traderId) {
        offers.remove(traderId);
        if (configDir == null)
            return;
        Path path = configDir.resolve(traderId + ".json");
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            BellaMod.LOGGER.warn("Could not delete offer file for trader '{}': {}", traderId, e.getMessage());
        }
    }

    public Set<String> getAllTraderIds() {
        return offers.keySet();
    }

    public void reload() {
        offers.clear();
        loadAll();
    }

    private void loadAll() {
        if (configDir == null)
            return;
        try (var stream = Files.list(configDir)) {
            stream.filter(p -> p.toString().endsWith(".json")).forEach(this::loadFile);
        } catch (IOException e) {
            BellaMod.LOGGER.warn("Could not list trader config directory: {}", e.getMessage());
        }
    }

    private void loadFile(Path path) {
        String traderId = path.getFileName().toString().replace(".json", "");
        try {
            String json = Files.readString(path);
            JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
            List<TraderOffer> list = new ArrayList<>();
            for (JsonElement el : arr) {
                list.add(deserializeOffer(el.getAsJsonObject()));
            }
            offers.put(traderId, list);
            BellaMod.LOGGER.info("Loaded {} offers for trader '{}'", list.size(), traderId);
        } catch (Exception e) {
            BellaMod.LOGGER.warn("Could not load offers for trader '{}': {}", traderId, e.getMessage());
        }
    }

    private void save(String traderId, List<TraderOffer> offerList) {
        if (configDir == null)
            return;
        Path path = configDir.resolve(traderId + ".json");
        JsonArray arr = new JsonArray();
        for (TraderOffer offer : offerList) {
            arr.add(serializeOffer(offer));
        }
        try {
            Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(arr));
        } catch (IOException e) {
            BellaMod.LOGGER.warn("Could not save offers for trader '{}': {}", traderId, e.getMessage());
        }
    }

    public TraderOffer deserializeOffer(JsonObject obj) {
        boolean enabled = !obj.has("enabled") || obj.get("enabled").getAsBoolean();

        // New format: "inputs" / "outputs" arrays
        if (obj.has("inputs")) {
            List<OfferSlot> inputs = deserializeSlots(obj.getAsJsonArray("inputs"));
            List<OfferSlot> outputs = deserializeSlots(obj.getAsJsonArray("outputs"));
            return new TraderOffer(inputs, outputs, enabled);
        }

        // Backward-compat: old format with single "input" / "output"
        List<OfferSlot> inputs = new ArrayList<>();
        List<OfferSlot> outputs = new ArrayList<>();

        JsonObject inputObj = obj.getAsJsonObject("input");
        String inputType = inputObj.get("type").getAsString();
        if ("money".equals(inputType)) {
            inputs.add(OfferSlot.money(inputObj.get("currency").getAsString(), inputObj.get("amount").getAsLong()));
        } else {
            OfferSlot s = OfferSlot.item(inputObj.get("item").getAsString(), inputObj.get("count").getAsInt());
            if (inputObj.has("nbt"))
                s.setItemNbt(inputObj.get("nbt").getAsString());
            inputs.add(s);
        }

        JsonObject outputObj = obj.getAsJsonObject("output");
        OfferSlot outSlot = OfferSlot.item(
                outputObj.get("item").getAsString(),
                outputObj.get("count").getAsInt(),
                outputObj.has("nbt") ? outputObj.get("nbt").getAsString() : null);
        outputs.add(outSlot);

        return new TraderOffer(inputs, outputs, enabled);
    }

    private List<OfferSlot> deserializeSlots(JsonArray arr) {
        List<OfferSlot> slots = new ArrayList<>();
        for (JsonElement el : arr) {
            JsonObject obj = el.getAsJsonObject();
            String type = obj.get("type").getAsString();
            if ("money".equals(type)) {
                slots.add(OfferSlot.money(obj.get("currency").getAsString(), obj.get("amount").getAsLong()));
            } else {
                OfferSlot s = OfferSlot.item(obj.get("item").getAsString(), obj.get("count").getAsInt());
                if (obj.has("nbt"))
                    s.setItemNbt(obj.get("nbt").getAsString());
                slots.add(s);
            }
        }
        return slots;
    }

    public JsonObject serializeOffer(TraderOffer offer) {
        JsonObject obj = new JsonObject();
        obj.addProperty("enabled", offer.isEnabled());
        obj.add("inputs", serializeSlots(offer.getInputSlots()));
        obj.add("outputs", serializeSlots(offer.getOutputSlots()));
        return obj;
    }

    private JsonArray serializeSlots(List<OfferSlot> slots) {
        JsonArray arr = new JsonArray();
        for (OfferSlot slot : slots) {
            JsonObject obj = new JsonObject();
            if (slot.getType() == OfferSlot.Type.MONEY) {
                obj.addProperty("type", "money");
                obj.addProperty("currency", slot.getCurrencyType());
                obj.addProperty("amount", slot.getAmount());
            } else {
                obj.addProperty("type", "item");
                obj.addProperty("item", slot.getItemId());
                obj.addProperty("count", slot.getItemCount());
                if (slot.getItemNbt() != null)
                    obj.addProperty("nbt", slot.getItemNbt());
            }
            arr.add(obj);
        }
        return arr;
    }
}
