package net.wisienek.bellamod.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.util.RaceTemplateFileManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Runtime registry for RaceTemplates loaded from datapacks.
 * Populated via DataPackRegistry.
 */
public class RaceTemplateManager {

    private static RaceTemplateManager INSTANCE;

    private final Map<String, RaceTemplate> templates = new HashMap<>();

    private RaceTemplateManager() {
    }

    public static RaceTemplateManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new RaceTemplateManager();
        }
        return INSTANCE;
    }

    // =========================
    // Registry control
    // =========================

    /**
     * Clears all loaded templates.
     * Called on datapack reload.
     */
    public void clear() {
        templates.clear();
        BellaMod.LOGGER.info("Cleared race templates");
    }

    /**
     * Registers a template.
     */
    public void add(RaceTemplate template) {
        if (template == null || template.getId() == null || template.getId().isBlank()) {
            BellaMod.LOGGER.warn("Attempted to register invalid race template");
            return;
        }

        templates.put(template.getId(), template);
        BellaMod.LOGGER.debug("Registered race template: {}", template.getId());
    }

    /**
     * Removes a template by ID.
     */
    public void remove(String id) {
        if (id != null && templates.remove(id) != null) {
            BellaMod.LOGGER.debug("Removed race template: {}", id);
        }
    }

    // =========================
    // Access
    // =========================

    /**
     * Get template by ID.
     */
    public RaceTemplate get(String id) {
        return templates.get(id);
    }

    /**
     * All templates.
     * Tries to get from DataPackRegistry first, then falls back to internal map.
     */
    public Collection<RaceTemplate> getAll() {
        return Collections.unmodifiableCollection(templates.values());
    }

    /**
     * Get all templates from registry (requires server instance).
     */
    public Collection<RaceTemplate> getAllFromRegistry(MinecraftServer server) {
        try {
            Registry<RaceTemplate> registry = server.registryAccess()
                    .registry(ModRegistries.RACE_TEMPLATES).orElse(null);
            if (registry != null && registry.size() > 0) {
                BellaMod.LOGGER.debug("Getting {} race templates from DataPackRegistry", registry.size());
                return registry.stream().toList();
            }
        } catch (Exception e) {
            BellaMod.LOGGER.warn("Error getting race templates from registry", e);
        }
        return Collections.emptyList();
    }

    /**
     * Populate from DataPackRegistry (called after datapack reload).
     * Preserves custom templates.
     */
    public void populateFromRegistry(MinecraftServer server) {
        Map<String, RaceTemplate> customTemplates = new HashMap<>();
        for (Map.Entry<String, RaceTemplate> entry : templates.entrySet()) {
            if (entry.getValue().isCustom()) {
                customTemplates.put(entry.getKey(), entry.getValue());
            }
        }

        clear();

        for (Map.Entry<String, RaceTemplate> entry : customTemplates.entrySet()) {
            templates.put(entry.getKey(), entry.getValue());
        }

        try {
            BellaMod.LOGGER.info("Attempting to populate race templates from DataPackRegistry...");
            var registryAccess = server.registryAccess();
            BellaMod.LOGGER.info("Registry access obtained");

            var registryOpt = registryAccess.registry(ModRegistries.RACE_TEMPLATES);
            if (registryOpt.isPresent()) {
                Registry<RaceTemplate> registry = registryOpt.get();
                BellaMod.LOGGER.info("Registry found, size: {}", registry.size());

                if (registry.size() > 0) {
                    for (var entry : registry.entrySet()) {
                        RaceTemplate template = entry.getValue();
                        ResourceKey<RaceTemplate> key = entry.getKey();
                        BellaMod.LOGGER.debug("Found race template: {} -> {}", key.location(), template.getId());

                        // Use the ResourceLocation as ID if template ID is empty
                        if (template.getId() == null || template.getId().isEmpty()) {
                            template.setId(key.location().toString());
                        }

                        if (templates.containsKey(template.getId()) && templates.get(template.getId()).isCustom()) {
                            BellaMod.LOGGER.debug("Skipping datapack template {} - custom template exists",
                                    template.getId());
                            continue;
                        }

                        template.setCustom(false);
                        add(template);
                    }
                    BellaMod.LOGGER.info("Populated {} race templates from DataPackRegistry ({} custom preserved)",
                            templates.size() - customTemplates.size(), customTemplates.size());
                } else {
                    BellaMod.LOGGER.warn(
                            "Registry exists but is empty! Check file location: data/bellamod/bellamod/race_templates/");
                }
            } else {
                BellaMod.LOGGER.warn("Registry not found! Is DataPackRegistryEvent.NewRegistry being called?");
            }
        } catch (Exception e) {
            BellaMod.LOGGER.error("Error populating from registry", e);
        }

        // Also load from server data folder (for races saved via GUI)
        loadFromServerDataFolder(server);
    }

    /**
     * Load race templates from server data folder.
     * These are races saved via the GUI and take precedence over datapack races.
     */
    private void loadFromServerDataFolder(MinecraftServer server) {
        Path racesDir = RaceTemplateFileManager.getServerRacesDir(server);
        if (!Files.exists(racesDir)) {
            return;
        }

        try {
            final int[] loaded = { 0 };
            Files.walk(racesDir)
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .forEach(jsonFile -> {
                        try {
                            String content = Files.readString(jsonFile);
                            JsonElement jsonElement = new Gson().fromJson(content, JsonElement.class);
                            var result = RaceTemplate.CODEC.parse(JsonOps.INSTANCE, jsonElement);

                            if (result.result().isPresent()) {
                                RaceTemplate template = result.result().get();

                                // Only add if not already loaded (datapack takes precedence unless custom)
                                if (!templates.containsKey(template.getId())) {
                                    template.setCustom(true);
                                    add(template);
                                    loaded[0]++;
                                    BellaMod.LOGGER.debug("Loaded race template from server data folder: {}",
                                            template.getId());
                                } else {
                                    // If already exists, mark as custom if it's from server data folder
                                    RaceTemplate existing = templates.get(template.getId());
                                    if (!existing.isCustom()) {
                                        // Replace datapack version with server data folder version
                                        template.setCustom(true);
                                        templates.put(template.getId(), template);
                                        loaded[0]++;
                                        BellaMod.LOGGER.debug(
                                                "Replaced datapack race template with server data folder version: {}",
                                                template.getId());
                                    }
                                }
                            } else {
                                BellaMod.LOGGER.warn("Failed to parse race template file {}: {}", jsonFile,
                                        result.error());
                            }
                        } catch (Exception e) {
                            BellaMod.LOGGER.warn("Error loading race template from file {}: {}", jsonFile,
                                    e.getMessage());
                        }
                    });
            if (loaded[0] > 0) {
                BellaMod.LOGGER.info("Loaded {} race templates from server data folder", loaded[0]);
            }
        } catch (Exception e) {
            BellaMod.LOGGER.error("Error loading race templates from server data folder", e);
        }
    }

    /**
     * Check existence.
     */
    public boolean has(String id) {
        return templates.containsKey(id);
    }

    /**
     * Template count.
     */
    public int size() {
        return templates.size();
    }
}
