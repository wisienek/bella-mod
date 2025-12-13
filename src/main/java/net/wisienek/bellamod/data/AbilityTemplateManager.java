package net.wisienek.bellamod.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.wisienek.bellamod.BellaMod;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Manager for ability templates
 * Stores reusable ability templates on the server
 */
public class AbilityTemplateManager {

	private static final String TEMPLATES_FILE = "ability_templates.dat";
	private static AbilityTemplateManager INSTANCE;

	private final Map<String, AbilityTemplate> templates = new HashMap<>();
	private MinecraftServer server;
	private File templatesFile;

	private AbilityTemplateManager () { }

	public static AbilityTemplateManager getInstance () {
		if ( INSTANCE == null ) {
			INSTANCE = new AbilityTemplateManager();
		}
		return INSTANCE;
	}

	/**
	 * Initialize with server instance
	 */
	public void initialize (MinecraftServer server) {
		this.server = server;
		File dataFolder = new File(server.getWorldPath(LevelResource.ROOT).toFile(), "bellamod_data");

		if ( !dataFolder.exists() ) {
			dataFolder.mkdirs();
		}

		this.templatesFile = new File(dataFolder, TEMPLATES_FILE);
		loadTemplates();

		// Create default templates if none exist
		if ( templates.isEmpty() ) {
			createDefaultTemplates();
			saveTemplates();
		}

		BellaMod.LOGGER.info("Ability Template Manager initialized with {} templates", templates.size());
	}

	/**
	 * Get a template by ID
	 */
	public AbilityTemplate getTemplate (String id) {
		return templates.get(id);
	}

	/**
	 * Get all templates
	 */
	public Collection<AbilityTemplate> getAllTemplates () {
		return new ArrayList<>(templates.values());
	}

	/**
	 * Get templates by category
	 */
	public List<AbilityTemplate> getTemplatesByCategory (AbilityCategory category) {
		return templates.values().stream().filter(t -> t.getCategory() == category).toList();
	}

	/**
	 * Add or update a template
	 */
	public void addTemplate (AbilityTemplate template) {
		templates.put(template.getId(), template);
		saveTemplates();
		BellaMod.LOGGER.info("Added/Updated template: {}", template.getId());
	}

	/**
	 * Remove a template
	 */
	public void removeTemplate (String id) {
		templates.remove(id);
		saveTemplates();
		BellaMod.LOGGER.info("Removed template: {}", id);
	}

	/**
	 * Load templates from disk
	 */
	private void loadTemplates () {
		if ( !templatesFile.exists() ) {
			BellaMod.LOGGER.info("No templates file found, will create default templates");
			return;
		}

		try {
			CompoundTag root = NbtIo.readCompressed(templatesFile);
			ListTag templatesList = root.getList("Templates", Tag.TAG_COMPOUND);

			templates.clear();
			for ( int i = 0; i < templatesList.size(); i++ ) {
				AbilityTemplate template = new AbilityTemplate();
				template.deserializeNBT(templatesList.getCompound(i));
				templates.put(template.getId(), template);
			}

			BellaMod.LOGGER.info("Loaded {} ability templates", templates.size());

		} catch ( IOException e ) {
			BellaMod.LOGGER.error("Failed to load ability templates", e);
		}
	}

	/**
	 * Save templates to disk
	 */
	private void saveTemplates () {
		try {
			CompoundTag root = new CompoundTag();
			ListTag templatesList = new ListTag();

			for ( AbilityTemplate template : templates.values() ) {
				templatesList.add(template.serializeNBT());
			}

			root.put("Templates", templatesList);
			NbtIo.writeCompressed(root, templatesFile);

		} catch ( IOException e ) {
			BellaMod.LOGGER.error("Failed to save ability templates", e);
		}
	}

	/**
	 * Create default ability templates
	 */
	private void createDefaultTemplates () {
		BellaMod.LOGGER.info("Creating default ability templates...");

		// Combat abilities
		AbilityTemplate swordmaster = new AbilityTemplate("combat_swordmaster", "Mistrzostwo miecza",
		                                                  AbilityCategory.COMBAT);
		swordmaster.setDescription("Zaawansowana technika walki mieczem");
		swordmaster.setStrengthPerLevel(2);
		swordmaster.setAgilityPerLevel(1);
		swordmaster.setBaseCost(10);
		swordmaster.setCostPerLevel(5);
		addTemplate(swordmaster);

		AbilityTemplate archery = new AbilityTemplate("combat_archery", "Łucznictwo", AbilityCategory.COMBAT);
		archery.setDescription("Umiejętność posługiwania się łukiem");
		archery.setAgilityPerLevel(3);
		archery.setBaseCost(10);
		archery.setCostPerLevel(5);
		addTemplate(archery);

		AbilityTemplate heavyArmor = new AbilityTemplate("combat_heavy_armor", "Ciężka zbroja", AbilityCategory.COMBAT);
		heavyArmor.setDescription("Trening w noszeniu ciężkiej zbroi");
		heavyArmor.setStrengthPerLevel(2);
		heavyArmor.setBaseCost(8);
		heavyArmor.setCostPerLevel(4);
		addTemplate(heavyArmor);

		// Magic abilities
		AbilityTemplate fireMagic = new AbilityTemplate("magic_fire", "Piromancja", AbilityCategory.MAGIC);
		fireMagic.setDescription("Kontrola nad żywiołem ognia");
		fireMagic.setIntelligencePerLevel(3);
		fireMagic.setBaseCost(15);
		fireMagic.setCostPerLevel(7);
		addTemplate(fireMagic);

		AbilityTemplate healing = new AbilityTemplate("magic_healing", "Uzdrawianie", AbilityCategory.MAGIC);
		healing.setDescription("Magia leczenia ran i chorób");
		healing.setIntelligencePerLevel(2);
		healing.setBaseCost(12);
		healing.setCostPerLevel(6);
		addTemplate(healing);

		AbilityTemplate illusion = new AbilityTemplate("magic_illusion", "Iluzje", AbilityCategory.MAGIC);
		illusion.setDescription("Tworzenie złudzeń i manipulacja percepcją");
		illusion.setIntelligencePerLevel(2);
		illusion.setAgilityPerLevel(1);
		illusion.setBaseCost(12);
		illusion.setCostPerLevel(6);
		addTemplate(illusion);

		// Craft abilities
		AbilityTemplate blacksmith = new AbilityTemplate("craft_blacksmith", "Kowalstwo", AbilityCategory.CRAFT);
		blacksmith.setDescription("Umiejętność kucia broni i zbroi");
		blacksmith.setStrengthPerLevel(1);
		blacksmith.setIntelligencePerLevel(2);
		blacksmith.setBaseCost(10);
		blacksmith.setCostPerLevel(5);
		addTemplate(blacksmith);

		AbilityTemplate alchemy = new AbilityTemplate("craft_alchemy", "Alchemia", AbilityCategory.CRAFT);
		alchemy.setDescription("Tworzenie mikstur i eliksirów");
		alchemy.setIntelligencePerLevel(3);
		alchemy.setBaseCost(12);
		alchemy.setCostPerLevel(6);
		addTemplate(alchemy);

		AbilityTemplate enchanting = new AbilityTemplate("craft_enchanting", "Zaklinanie", AbilityCategory.CRAFT);
		enchanting.setDescription("Nakładanie magicznych właściwości na przedmioty");
		enchanting.setIntelligencePerLevel(2);
		enchanting.setBaseCost(15);
		enchanting.setCostPerLevel(7);
		addTemplate(enchanting);

		// Racial abilities
		AbilityTemplate elfAgility = new AbilityTemplate("racial_elf_agility", "Zwinność elfa", AbilityCategory.RACIAL);
		elfAgility.setDescription("Wrodzona zwinność i refleks elfów");
		elfAgility.setAgilityPerLevel(2);
		elfAgility.setBaseCost(0);
		elfAgility.setCostPerLevel(0);
		addTemplate(elfAgility);

		AbilityTemplate dwarfStrength = new AbilityTemplate("racial_dwarf_strength", "Siła krasnoluda",
		                                                    AbilityCategory.RACIAL);
		dwarfStrength.setDescription("Naturalna siła i wytrzymałość krasnoludów");
		dwarfStrength.setStrengthPerLevel(2);
		dwarfStrength.setBaseCost(0);
		dwarfStrength.setCostPerLevel(0);
		addTemplate(dwarfStrength);

		BellaMod.LOGGER.info("Created {} default templates", templates.size());
	}
}