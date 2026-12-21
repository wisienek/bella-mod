package net.wisienek.bellamod.data;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.wisienek.bellamod.BellaMod;

import java.util.*;

/**
 * Runtime registry for AbilityTemplates loaded from datapacks.
 * Populated via DataPackRegistry.
 */
public class AbilityTemplateManager {

	private static AbilityTemplateManager INSTANCE;

	private final Map<String, AbilityTemplate> templates = new HashMap<>();

	private AbilityTemplateManager() {
	}

	public static AbilityTemplateManager getInstance() {
		if (INSTANCE == null) {
			INSTANCE = new AbilityTemplateManager();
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
		BellaMod.LOGGER.info("Cleared ability templates");
	}

	/**
	 * Registers a template.
	 */
	public void add(AbilityTemplate template) {
		if (template == null || template.getId() == null || template.getId().isBlank()) {
			BellaMod.LOGGER.warn("Attempted to register invalid ability template");
			return;
		}

		templates.put(template.getId(), template);
		BellaMod.LOGGER.debug("Registered ability template: {}", template.getId());
	}

	/**
	 * Removes a template by ID.
	 */
	public void remove(String id) {
		if (id != null && templates.remove(id) != null) {
			BellaMod.LOGGER.debug("Removed ability template: {}", id);
		}
	}

	// =========================
	// Access
	// =========================

	/**
	 * Get template by ID.
	 */
	public AbilityTemplate get(String id) {
		return templates.get(id);
	}

	/**
	 * All templates.
	 * Tries to get from DataPackRegistry first, then falls back to internal map.
	 */
	public Collection<AbilityTemplate> getAll() {
		return Collections.unmodifiableCollection(templates.values());
	}

	/**
	 * Get all templates filtered by whitelist/blacklist for a specific player.
	 * Custom abilities with whitelist/blacklist are filtered based on player UUID.
	 * Non-custom abilities or custom abilities without whitelist are always
	 * included.
	 * 
	 * @param playerUUID The UUID of the player to filter for, or null to include
	 *                   all
	 * @return Collection of templates available to the player
	 */
	public Collection<AbilityTemplate> getAllForPlayer(UUID playerUUID) {
		if (playerUUID == null) {
			return getAll();
		}

		return templates.values().stream()
				.filter(AbilityTemplate::isVisibleToPlayers)
				.filter(template -> template.isWhitelisted(playerUUID))
				.toList();
	}

	/**
	 * Get all templates from registry (requires server instance).
	 */
	public Collection<AbilityTemplate> getAllFromRegistry(MinecraftServer server) {
		try {
			Registry<AbilityTemplate> registry = server.registryAccess()
					.registry(ModRegistries.ABILITY_TEMPLATES).orElse(null);
			if (registry != null && registry.size() > 0) {
				BellaMod.LOGGER.debug("Getting {} templates from DataPackRegistry", registry.size());
				return registry.stream().toList();
			}
		} catch (Exception e) {
			BellaMod.LOGGER.warn("Error getting templates from registry", e);
		}
		return Collections.emptyList();
	}

	/**
	 * Populate from DataPackRegistry (called after datapack reload).
	 * Preserves custom templates.
	 */
	public void populateFromRegistry(MinecraftServer server) {
		Map<String, AbilityTemplate> customTemplates = new HashMap<>();
		for (Map.Entry<String, AbilityTemplate> entry : templates.entrySet()) {
			if (entry.getValue().isCustom()) {
				customTemplates.put(entry.getKey(), entry.getValue());
			}
		}

		clear();

		for (Map.Entry<String, AbilityTemplate> entry : customTemplates.entrySet()) {
			templates.put(entry.getKey(), entry.getValue());
		}

		try {
			BellaMod.LOGGER.info("Attempting to populate from DataPackRegistry...");
			var registryAccess = server.registryAccess();
			BellaMod.LOGGER.info("Registry access obtained");

			var registryOpt = registryAccess.registry(ModRegistries.ABILITY_TEMPLATES);
			if (registryOpt.isPresent()) {
				Registry<AbilityTemplate> registry = registryOpt.get();
				BellaMod.LOGGER.info("Registry found, size: {}", registry.size());

				if (registry.size() > 0) {
					for (var entry : registry.entrySet()) {
						AbilityTemplate template = entry.getValue();
						ResourceKey<AbilityTemplate> key = entry.getKey();
						BellaMod.LOGGER.debug("Found template: {} -> {}", key.location(), template.getId());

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
					BellaMod.LOGGER.info("Populated {} templates from DataPackRegistry ({} custom preserved)",
							templates.size() - customTemplates.size(), customTemplates.size());
				} else {
					BellaMod.LOGGER.warn(
							"Registry exists but is empty! Check file location: data/bellamod/bellamod/ability_templates/");
				}
			} else {
				BellaMod.LOGGER.warn("Registry not found! Is DataPackRegistryEvent.NewRegistry being called?");
			}
		} catch (Exception e) {
			BellaMod.LOGGER.error("Error populating from registry", e);
		}
	}

	/**
	 * Templates by type (Offensive / Defensive / Craft / Science / Adaptation /
	 * Magic / Racial).
	 */
	public List<AbilityTemplate> getByType(AbilityType type) {
		return templates.values().stream().filter(t -> t.getType() == type).toList();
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
