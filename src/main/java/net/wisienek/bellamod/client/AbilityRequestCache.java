package net.wisienek.bellamod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.wisienek.bellamod.BellaMod;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AbilityRequestCache {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long CACHE_DURATION_MS = 60 * 60 * 1000;

    private static AbilityRequestCache instance;
    private final File cacheFile;
    private List<CachedRequest> requests = new ArrayList<>();

    private AbilityRequestCache() {
        Path gameDir = Minecraft.getInstance().gameDirectory.toPath();
        Path cacheDir = gameDir.resolve("bellamod");
        try {
            Files.createDirectories(cacheDir);
        } catch (IOException e) {
            BellaMod.LOGGER.error("Failed to create cache directory", e);
        }
        this.cacheFile = cacheDir.resolve("ability_requests.json").toFile();
        loadCache();
    }

    public static AbilityRequestCache getInstance() {
        if (instance == null) {
            instance = new AbilityRequestCache();
        }
        return instance;
    }

    public void addRequest(UUID playerId, String templateId, int level, boolean isLevelUp) {
        requests.removeIf(r -> r.playerId.equals(playerId) && r.templateId.equals(templateId));

        CachedRequest request = new CachedRequest(playerId, templateId, level, isLevelUp, System.currentTimeMillis());
        requests.add(request);
        saveCache();
    }

    public boolean hasRecentRequest(UUID playerId, String templateId) {
        long now = System.currentTimeMillis();
        return requests.stream().anyMatch(r -> r.playerId.equals(playerId) && r.templateId.equals(templateId)
                && (now - r.timestamp) < CACHE_DURATION_MS);
    }

    public void clearExpired() {
        long now = System.currentTimeMillis();
        requests.removeIf(r -> (now - r.timestamp) >= CACHE_DURATION_MS);
        saveCache();
    }

    private void loadCache() {
        if (!cacheFile.exists()) {
            requests = new ArrayList<>();
            return;
        }

        try (FileReader reader = new FileReader(cacheFile)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            JsonArray requestsArray = root.getAsJsonArray("requests");
            requests = new ArrayList<>();

            if (requestsArray != null) {
                for (JsonElement element : requestsArray) {
                    JsonObject obj = element.getAsJsonObject();
                    UUID playerId = UUID.fromString(obj.get("playerId").getAsString());
                    String templateId = obj.get("templateId").getAsString();
                    int level = obj.get("level").getAsInt();
                    boolean isLevelUp = obj.get("isLevelUp").getAsBoolean();
                    long timestamp = obj.get("timestamp").getAsLong();

                    requests.add(new CachedRequest(playerId, templateId, level, isLevelUp, timestamp));
                }
            }

            clearExpired();
        } catch (Exception e) {
            BellaMod.LOGGER.error("Failed to load ability request cache", e);
            requests = new ArrayList<>();
        }
    }

    private void saveCache() {
        try (FileWriter writer = new FileWriter(cacheFile)) {
            JsonObject root = new JsonObject();
            JsonArray requestsArray = new JsonArray();

            for (CachedRequest request : requests) {
                JsonObject obj = new JsonObject();
                obj.addProperty("playerId", request.playerId.toString());
                obj.addProperty("templateId", request.templateId);
                obj.addProperty("level", request.level);
                obj.addProperty("isLevelUp", request.isLevelUp);
                obj.addProperty("timestamp", request.timestamp);
                requestsArray.add(obj);
            }

            root.add("requests", requestsArray);
            GSON.toJson(root, writer);
        } catch (Exception e) {
            BellaMod.LOGGER.error("Failed to save ability request cache", e);
        }
    }

    private static class CachedRequest {
        final UUID playerId;
        final String templateId;
        final int level;
        final boolean isLevelUp;
        final long timestamp;

        CachedRequest(UUID playerId, String templateId, int level, boolean isLevelUp, long timestamp) {
            this.playerId = playerId;
            this.templateId = templateId;
            this.level = level;
            this.isLevelUp = isLevelUp;
            this.timestamp = timestamp;
        }
    }
}
