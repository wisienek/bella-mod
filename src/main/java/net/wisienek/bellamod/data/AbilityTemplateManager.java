package net.wisienek.bellamod.data;

import net.wisienek.bellamod.BellaMod;

import java.util.*;

/**
 * Runtime registry for AbilityTemplates loaded from datapacks.
 * Populated via AbilityTemplateReloadListener.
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
	 */
	public Collection<AbilityTemplate> getAll() {
		return Collections.unmodifiableCollection(templates.values());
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
