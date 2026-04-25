package net.wisienek.bellamod.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.wisienek.bellamod.util.TextSanitizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PlayerCharacterData {

	// =========================
	// Profile (PUBLIC)
	// =========================

	private String characterName = "";
	private String characterLastname = "";
	private int age = 0;
	private int looksAge = 0; // How old the player looks (e.g., born 30 years ago but looks 20)
	private String dateOfBirth = "";
	private String race = "";
	private String description = "";
	private String forumCharacterSheetUrl = "";
	private String adminPanelUrl = ""; // Admin only
	private String personality = "";
	private String appearance = "";
	private String oocNotes = "";

	// Monthly money configuration (Złotnik, Srebrnik, Miedziak)
	private int monthlyZlotnik = 0;
	private int monthlySrebrnik = 0;
	private int monthlyMiedziak = 0;

	// =========================
	// Race (descriptive only)
	// =========================

	private String raceId = "";
	private String raceSpecialization = "";
	private final List<String> selectedAttributeIds = new ArrayList<>(); // Selected positive attributes

	// =========================
	// Base Statistics (ONLY 3)
	// =========================

	private int baseStrength = 10;
	private int baseAgility = 10;
	private int baseIntelligence = 10;

	// =========================
	// Calculated Statistics
	// =========================

	private int totalStrength = 10;
	private int totalAgility = 10;
	private int totalIntelligence = 10;

	// =========================
	// Skill Points (AP - Ability Points)
	// =========================

	private int availableSkillPoints = 0; // Directly tracked available PUs

	// =========================
	// Abilities
	// =========================

	private final List<CharacterAbility> abilities = new ArrayList<>();

	// Ability application cooldown tracking (templateId -> last application
	// timestamp in milliseconds)
	private final Map<String, Long> abilityApplicationCooldowns = new HashMap<>();

	private UUID playerUUID;

	public PlayerCharacterData(UUID playerUUID) {
		this.playerUUID = playerUUID;
	}

	// =========================
	// UI aliases (used by screens)
	// =========================

	public String getName() {
		return characterName;
	}

	public void setName(String name) {
		this.characterName = name;
	}

	// =========================
	// Profile getters/setters
	// =========================

	public int getAge() {
		return age;
	}

	public void setAge(int age) {
		this.age = age;
	}

	public String getDateOfBirth() {
		return dateOfBirth;
	}

	public void setDateOfBirth(String dob) {
		this.dateOfBirth = dob;
	}

	public String getPersonality() {
		return personality;
	}

	public void setPersonality(String personality) {
		this.personality = personality;
	}

	public String getAppearance() {
		return appearance;
	}

	public void setAppearance(String appearance) {
		this.appearance = appearance;
	}

	public String getOocNotes() {
		return oocNotes;
	}

	public void setOocNotes(String notes) {
		this.oocNotes = notes;
	}

	public String getLastname() {
		return characterLastname;
	}

	public void setLastname(String lastname) {
		this.characterLastname = lastname;
	}

	public int getLooksAge() {
		return looksAge;
	}

	public void setLooksAge(int looksAge) {
		this.looksAge = looksAge;
	}

	public String getRace() {
		return race;
	}

	public void setRace(String race) {
		this.race = race;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getForumCharacterSheetUrl() {
		return forumCharacterSheetUrl;
	}

	public void setForumCharacterSheetUrl(String url) {
		this.forumCharacterSheetUrl = url;
	}

	public String getAdminPanelUrl() {
		return adminPanelUrl;
	}

	public void setAdminPanelUrl(String url) {
		this.adminPanelUrl = url;
	}

	public int getMonthlyZlotnik() {
		return monthlyZlotnik;
	}

	public void setMonthlyZlotnik(int value) {
		this.monthlyZlotnik = Math.max(0, value);
	}

	public int getMonthlySrebrnik() {
		return monthlySrebrnik;
	}

	public void setMonthlySrebrnik(int value) {
		this.monthlySrebrnik = Math.max(0, value);
	}

	public int getMonthlyMiedziak() {
		return monthlyMiedziak;
	}

	public void setMonthlyMiedziak(int value) {
		this.monthlyMiedziak = Math.max(0, value);
	}

	// =========================
	// Race
	// =========================

	public String getRaceId() {
		return raceId;
	}

	public void setRaceId(String raceId) {
		this.raceId = raceId;
		// Update base stats from race template when race is set
		if (raceId != null && !raceId.isEmpty()) {
			RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(raceId);
			if (raceTemplate != null) {
				this.baseStrength = raceTemplate.getBaseStrength();
				this.baseAgility = raceTemplate.getBaseAgility();
				this.baseIntelligence = raceTemplate.getBaseIntelligence();
			}
		}
		recalculateStats();
	}

	public String getRaceSpecialization() {
		return raceSpecialization;
	}

	public void setRaceSpecialization(String raceSpecialization) {
		this.raceSpecialization = raceSpecialization;
	}

	public List<String> getSelectedAttributeIds() {
		return new ArrayList<>(selectedAttributeIds);
	}

	public void setSelectedAttributeIds(List<String> attributeIds) {
		this.selectedAttributeIds.clear();
		if (attributeIds != null) {
			this.selectedAttributeIds.addAll(attributeIds);
		}
		recalculateStats();
	}

	// =========================
	// Final stats (READ ONLY)
	// =========================

	public int getStrength() {
		return totalStrength;
	}

	public int getAgility() {
		return totalAgility;
	}

	public int getIntelligence() {
		return totalIntelligence;
	}

	public int getBaseStrength() {
		// Get from race template dynamically
		if (raceId != null && !raceId.isEmpty()) {
			RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(raceId);
			if (raceTemplate != null) {
				return raceTemplate.getBaseStrength();
			}
		}
		return baseStrength; // Fallback to stored value (for backward compatibility)
	}

	public int getBaseAgility() {
		// Get from race template dynamically
		if (raceId != null && !raceId.isEmpty()) {
			RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(raceId);
			if (raceTemplate != null) {
				return raceTemplate.getBaseAgility();
			}
		}
		return baseAgility; // Fallback to stored value (for backward compatibility)
	}

	public int getBaseIntelligence() {
		// Get from race template dynamically
		if (raceId != null && !raceId.isEmpty()) {
			RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(raceId);
			if (raceTemplate != null) {
				return raceTemplate.getBaseIntelligence();
			}
		}
		return baseIntelligence; // Fallback to stored value (for backward compatibility)
	}

	// =========================
	// Base stats setters
	// =========================

	public void setBaseStrength(int value) {
		this.baseStrength = value;
		recalculateStats();
	}

	public void setBaseAgility(int value) {
		this.baseAgility = value;
		recalculateStats();
	}

	public void setBaseIntelligence(int value) {
		this.baseIntelligence = value;
		recalculateStats();
	}

	// =========================
	// Skill Points (AP - Ability Points)
	// =========================

	public int getAvailableSkillPoints() {
		return availableSkillPoints;
	}

	public void setAvailableSkillPoints(int points) {
		this.availableSkillPoints = Math.max(0, points);
	}

	// =========================
	// Abilities
	// =========================

	public List<CharacterAbility> getAbilities() {
		return new ArrayList<>(abilities);
	}

	public List<CharacterAbility> getApprovedAbilities() {
		return abilities.stream().filter(a -> a.getStatus() == AbilityStatus.APPROVED).toList();
	}

	public void addAbility(CharacterAbility ability) {
		abilities.add(ability);
		if (ability.getStatus() == AbilityStatus.APPROVED) {
			recalculateStats();
		}
	}

	public void removeAbility(UUID abilityId) {
		abilities.removeIf(a -> a.getId().equals(abilityId));
		recalculateStats();
	}

	// =========================
	// Ability Application Cooldowns
	// =========================

	public void setLastApplicationTime(String templateId, long timestamp) {
		abilityApplicationCooldowns.put(templateId, timestamp);
	}

	public Long getLastApplicationTime(String templateId) {
		return abilityApplicationCooldowns.get(templateId);
	}

	public void clearApplicationCooldown(String templateId) {
		abilityApplicationCooldowns.remove(templateId);
	}

	public boolean canApplyForAbility(String templateId) {
		Long lastTime = abilityApplicationCooldowns.get(templateId);
		if (lastTime == null) {
			return true;
		}
		long oneMonthInMillis = 30L * 24L * 60L * 60L * 1000L; // 30 days
		return (System.currentTimeMillis() - lastTime) >= oneMonthInMillis;
	}

	public long getNextAvailableTime(String templateId) {
		Long lastTime = abilityApplicationCooldowns.get(templateId);
		if (lastTime == null) {
			return System.currentTimeMillis();
		}
		long oneMonthInMillis = 30L * 24L * 60L * 60L * 1000L; // 30 days
		return lastTime + oneMonthInMillis;
	}

	/**
	 * Returns the number of abilities currently in PENDING status.
	 */
	public int getPendingAbilityCount() {
		return (int) abilities.stream()
				.filter(a -> a.getStatus() == AbilityStatus.PENDING)
				.count();
	}

	public boolean hasAnyPendingAbility() {
		return getPendingAbilityCount() > 0;
	}

	// =========================
	// Core calculation logic
	// =========================

	public void recalculateStats() {
		// Get base stats from race template dynamically
		int raceBaseStrength = 10; // Default fallback
		int raceBaseAgility = 10; // Default fallback
		int raceBaseIntelligence = 10; // Default fallback

		RaceTemplate raceTemplate = null;
		if (raceId != null && !raceId.isEmpty()) {
			raceTemplate = RaceTemplateManager.getInstance().get(raceId);
			if (raceTemplate != null) {
				raceBaseStrength = raceTemplate.getBaseStrength();
				raceBaseAgility = raceTemplate.getBaseAgility();
				raceBaseIntelligence = raceTemplate.getBaseIntelligence();
				this.baseStrength = raceBaseStrength;
				this.baseAgility = raceBaseAgility;
				this.baseIntelligence = raceBaseIntelligence;
			}
		}

		totalStrength = raceBaseStrength;
		totalAgility = raceBaseAgility;
		totalIntelligence = raceBaseIntelligence;

		if (raceTemplate != null) {
			// Apply only SELECTED positive attributes (they cost PUs)
			for (RaceAttribute attr : raceTemplate.getPositiveAttributes()) {
				if (selectedAttributeIds.contains(attr.getId())) {
					totalStrength += attr.getStrengthBonus();
					totalAgility += attr.getAgilityBonus();
					totalIntelligence += attr.getIntelligenceBonus();
				}
			}
			// Apply ALL negative attributes (they're required by default and cost no PUs)
			for (RaceAttribute attr : raceTemplate.getNegativeAttributes()) {
				totalStrength += attr.getStrengthBonus();
				totalAgility += attr.getAgilityBonus();
				totalIntelligence += attr.getIntelligenceBonus();
			}
		}

		// Add modifiers from selected specialization
		if (raceTemplate != null && raceSpecialization != null && !raceSpecialization.isEmpty()) {
			for (RaceSpecialization spec : raceTemplate.getSpecializations()) {
				if (spec.getId().equals(raceSpecialization)) {
					totalStrength += spec.getStrengthBonus();
					totalAgility += spec.getAgilityBonus();
					totalIntelligence += spec.getIntelligenceBonus();
					break;
				}
			}
		}

		// PU calculation removed - availableSkillPoints is now directly tracked
		// and updated on every action (character creation, admin actions, ability
		// learning, etc.)

		// Only APPROVED abilities affect stats
		for (CharacterAbility ability : abilities) {
			if (ability.getStatus() == AbilityStatus.APPROVED) {
				totalStrength += ability.getStrengthModifier();
				totalAgility += ability.getAgilityModifier();
				totalIntelligence += ability.getIntelligenceModifier();
			}
		}
	}

	// =========================
	// NBT
	// =========================

	public CompoundTag serializeNBT() {
		CompoundTag tag = new CompoundTag();

		tag.putString("CharacterName", characterName);
		tag.putString("CharacterLastname", characterLastname);
		tag.putInt("Age", age);
		tag.putInt("LooksAge", looksAge);
		tag.putString("DateOfBirth", dateOfBirth);
		tag.putString("Race", race);
		tag.putString("Description", description);
		tag.putString("ForumCharacterSheetUrl", forumCharacterSheetUrl);
		tag.putString("AdminPanelUrl", adminPanelUrl);
		tag.putString("Personality", personality);
		tag.putString("Appearance", appearance);
		tag.putString("OOCNotes", oocNotes);
		tag.putInt("MonthlyZlotnik", monthlyZlotnik);
		tag.putInt("MonthlySrebrnik", monthlySrebrnik);
		tag.putInt("MonthlyMiedziak", monthlyMiedziak);

		tag.putString("RaceId", raceId);
		tag.putString("RaceSpecialization", raceSpecialization);

		ListTag selectedAttributesList = new ListTag();
		for (String attrId : selectedAttributeIds) {
			selectedAttributesList.add(net.minecraft.nbt.StringTag.valueOf(attrId));
		}
		tag.put("SelectedAttributeIds", selectedAttributesList);

		// Base stats are not saved - they are dynamically calculated from race template

		tag.putInt("AvailableSkillPoints", availableSkillPoints);

		ListTag abilitiesList = new ListTag();
		for (CharacterAbility ability : abilities) {
			abilitiesList.add(ability.serializeNBT());
		}
		tag.put("Abilities", abilitiesList);

		CompoundTag cooldownsTag = new CompoundTag();
		for (Map.Entry<String, Long> entry : abilityApplicationCooldowns.entrySet()) {
			cooldownsTag.putLong(entry.getKey(), entry.getValue());
		}
		tag.put("AbilityApplicationCooldowns", cooldownsTag);

		tag.putUUID("PlayerUUID", playerUUID);
		return tag;
	}

	public void deserializeNBT(CompoundTag tag) {
		characterName = tag.getString("CharacterName");
		characterLastname = tag.getString("CharacterLastname");
		age = tag.getInt("Age");
		looksAge = tag.contains("LooksAge") ? tag.getInt("LooksAge") : age;
		dateOfBirth = tag.getString("DateOfBirth");
		race = tag.getString("Race");
		description = tag.getString("Description");
		forumCharacterSheetUrl = tag.getString("ForumCharacterSheetUrl");
		adminPanelUrl = tag.getString("AdminPanelUrl");
		personality = tag.getString("Personality");
		appearance = tag.getString("Appearance");
		oocNotes = tag.getString("OOCNotes");
		monthlyZlotnik = tag.contains("MonthlyZlotnik") ? tag.getInt("MonthlyZlotnik") : 0;
		monthlySrebrnik = tag.contains("MonthlySrebrnik") ? tag.getInt("MonthlySrebrnik") : 0;
		monthlyMiedziak = tag.contains("MonthlyMiedziak") ? tag.getInt("MonthlyMiedziak") : 0;

		raceId = tag.getString("RaceId");
		raceSpecialization = tag.getString("RaceSpecialization");

		selectedAttributeIds.clear();
		if (tag.contains("SelectedAttributeIds", Tag.TAG_LIST)) {
			ListTag selectedAttributesList = tag.getList("SelectedAttributeIds", Tag.TAG_STRING);
			for (int i = 0; i < selectedAttributesList.size(); i++) {
				selectedAttributeIds.add(selectedAttributesList.getString(i));
			}
		}

		if ((raceId == null || raceId.isEmpty()) && race != null && !race.isEmpty()) {
			RaceTemplateManager manager = RaceTemplateManager.getInstance();
			RaceTemplate found = manager.get(race);
			if (found == null) {
				for (RaceTemplate r : manager.getAll()) {
					if (TextSanitizer.stripLegacyFormatting(r.getName()).equalsIgnoreCase(race)) {
						raceId = r.getId();
						break;
					}
				}
			} else {
				raceId = race;
			}
		}

		if (raceId != null && !raceId.isEmpty()) {
			RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(raceId);
			if (raceTemplate != null) {
				baseStrength = raceTemplate.getBaseStrength();
				baseAgility = raceTemplate.getBaseAgility();
				baseIntelligence = raceTemplate.getBaseIntelligence();
			} else {
				baseStrength = 10;
				baseAgility = 10;
				baseIntelligence = 10;
			}
		} else {
			baseStrength = 10;
			baseAgility = 10;
			baseIntelligence = 10;
		}

		availableSkillPoints = tag.getInt("AvailableSkillPoints");

		abilities.clear();
		ListTag abilitiesList = tag.getList("Abilities", Tag.TAG_COMPOUND);
		for (int i = 0; i < abilitiesList.size(); i++) {
			CharacterAbility ability = new CharacterAbility();
			ability.deserializeNBT(abilitiesList.getCompound(i));
			abilities.add(ability);
		}

		abilityApplicationCooldowns.clear();
		if (tag.contains("AbilityApplicationCooldowns", Tag.TAG_COMPOUND)) {
			CompoundTag cooldownsTag = tag.getCompound("AbilityApplicationCooldowns");
			for (String key : cooldownsTag.getAllKeys()) {
				abilityApplicationCooldowns.put(key, cooldownsTag.getLong(key));
			}
		}

		playerUUID = tag.getUUID("PlayerUUID");
		recalculateStats();
	}

	public UUID getPlayerUUID() {
		return playerUUID;
	}

	// =========================
	// JSON Serialization
	// =========================

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public JsonObject serializeJSON() {
		JsonObject json = new JsonObject();

		json.addProperty("characterName", characterName);
		json.addProperty("characterLastname", characterLastname);
		json.addProperty("age", age);
		json.addProperty("looksAge", looksAge);
		json.addProperty("dateOfBirth", dateOfBirth);
		json.addProperty("race", race);
		json.addProperty("description", description);
		json.addProperty("forumCharacterSheetUrl", forumCharacterSheetUrl);
		json.addProperty("adminPanelUrl", adminPanelUrl);
		json.addProperty("personality", personality);
		json.addProperty("appearance", appearance);
		json.addProperty("oocNotes", oocNotes);
		json.addProperty("monthlyZlotnik", monthlyZlotnik);
		json.addProperty("monthlySrebrnik", monthlySrebrnik);
		json.addProperty("monthlyMiedziak", monthlyMiedziak);

		json.addProperty("raceId", raceId);
		json.addProperty("raceSpecialization", raceSpecialization);

		JsonArray selectedAttributesArray = new JsonArray();
		for (String attrId : selectedAttributeIds) {
			selectedAttributesArray.add(attrId);
		}
		json.add("selectedAttributeIds", selectedAttributesArray);

		// Base stats are not saved - they are dynamically calculated from race template

		json.addProperty("availableSkillPoints", availableSkillPoints);

		JsonArray abilitiesArray = new JsonArray();
		for (CharacterAbility ability : abilities) {
			JsonObject abilityJson = new JsonObject();
			abilityJson.addProperty("id", ability.getId().toString());
			abilityJson.addProperty("templateId", ability.getTemplateId());
			abilityJson.addProperty("customName", ability.getCustomName());
			abilityJson.addProperty("customDescription", ability.getCustomDescription());
			abilityJson.addProperty("type", ability.getType().name());
			abilityJson.addProperty("level", ability.getLevel());
			abilityJson.addProperty("status", ability.getStatus().name());
			abilityJson.addProperty("rejectionReason", ability.getRejectionReason());
			abilityJson.addProperty("strengthModifier", ability.getStrengthModifier());
			abilityJson.addProperty("agilityModifier", ability.getAgilityModifier());
			abilityJson.addProperty("intelligenceModifier", ability.getIntelligenceModifier());
			abilityJson.addProperty("cost", ability.getCost());
			abilitiesArray.add(abilityJson);
		}
		json.add("abilities", abilitiesArray);

		JsonObject cooldownsJson = new JsonObject();
		for (Map.Entry<String, Long> entry : abilityApplicationCooldowns.entrySet()) {
			cooldownsJson.addProperty(entry.getKey(), entry.getValue());
		}
		json.add("abilityApplicationCooldowns", cooldownsJson);

		json.addProperty("playerUUID", playerUUID.toString());

		return json;
	}

	public void deserializeJSON(JsonObject json) {
		characterName = json.has("characterName") ? json.get("characterName").getAsString() : "";
		characterLastname = json.has("characterLastname") ? json.get("characterLastname").getAsString() : "";
		age = json.has("age") ? json.get("age").getAsInt() : 0;
		looksAge = json.has("looksAge") ? json.get("looksAge").getAsInt() : age;
		dateOfBirth = json.has("dateOfBirth") ? json.get("dateOfBirth").getAsString() : "";
		race = json.has("race") ? json.get("race").getAsString() : "";
		description = json.has("description") ? json.get("description").getAsString() : "";
		forumCharacterSheetUrl = json.has("forumCharacterSheetUrl") ? json.get("forumCharacterSheetUrl").getAsString()
				: "";
		adminPanelUrl = json.has("adminPanelUrl") ? json.get("adminPanelUrl").getAsString() : "";
		personality = json.has("personality") ? json.get("personality").getAsString() : "";
		appearance = json.has("appearance") ? json.get("appearance").getAsString() : "";
		oocNotes = json.has("oocNotes") ? json.get("oocNotes").getAsString() : "";
		monthlyZlotnik = json.has("monthlyZlotnik") ? json.get("monthlyZlotnik").getAsInt() : 0;
		monthlySrebrnik = json.has("monthlySrebrnik") ? json.get("monthlySrebrnik").getAsInt() : 0;
		monthlyMiedziak = json.has("monthlyMiedziak") ? json.get("monthlyMiedziak").getAsInt() : 0;

		raceId = json.has("raceId") ? json.get("raceId").getAsString() : "";
		raceSpecialization = json.has("raceSpecialization") ? json.get("raceSpecialization").getAsString() : "";

		selectedAttributeIds.clear();
		if (json.has("selectedAttributeIds") && json.get("selectedAttributeIds").isJsonArray()) {
			JsonArray selectedAttributesArray = json.getAsJsonArray("selectedAttributeIds");
			for (int i = 0; i < selectedAttributesArray.size(); i++) {
				selectedAttributeIds.add(selectedAttributesArray.get(i).getAsString());
			}
		}

		if ((raceId == null || raceId.isEmpty()) && race != null && !race.isEmpty()) {
			RaceTemplateManager manager = RaceTemplateManager.getInstance();
			RaceTemplate found = manager.get(race);
			if (found == null) {
				for (RaceTemplate r : manager.getAll()) {
					if (TextSanitizer.stripLegacyFormatting(r.getName()).equalsIgnoreCase(race)) {
						raceId = r.getId();
						break;
					}
				}
			} else {
				raceId = race;
			}
		}

		if (raceId != null && !raceId.isEmpty()) {
			RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(raceId);
			if (raceTemplate != null) {
				baseStrength = raceTemplate.getBaseStrength();
				baseAgility = raceTemplate.getBaseAgility();
				baseIntelligence = raceTemplate.getBaseIntelligence();
			} else {
				// Fallback to defaults if race template not found
				baseStrength = 10;
				baseAgility = 10;
				baseIntelligence = 10;
			}
		} else {
			// No race set, use defaults
			baseStrength = 10;
			baseAgility = 10;
			baseIntelligence = 10;
		}

		availableSkillPoints = json.has("availableSkillPoints") ? json.get("availableSkillPoints").getAsInt() : 0;

		abilities.clear();
		if (json.has("abilities") && json.get("abilities").isJsonArray()) {
			JsonArray abilitiesArray = json.getAsJsonArray("abilities");
			for (int i = 0; i < abilitiesArray.size(); i++) {
				JsonObject abilityJson = abilitiesArray.get(i).getAsJsonObject();
				CharacterAbility ability = new CharacterAbility();
				if (abilityJson.has("id")) {
					ability.setId(UUID.fromString(abilityJson.get("id").getAsString()));
				}
				if (abilityJson.has("templateId")) {
					ability.setTemplateId(abilityJson.get("templateId").getAsString());
				}
				if (abilityJson.has("customName")) {
					ability.setCustomName(abilityJson.get("customName").getAsString());
				}
				if (abilityJson.has("customDescription")) {
					ability.setCustomDescription(abilityJson.get("customDescription").getAsString());
				}
				if (abilityJson.has("type")) {
					ability.setType(AbilityType.valueOf(abilityJson.get("type").getAsString()));
				}
				if (abilityJson.has("level")) {
					ability.setLevel(abilityJson.get("level").getAsInt());
				}
				if (abilityJson.has("status")) {
					ability.setStatus(AbilityStatus.valueOf(abilityJson.get("status").getAsString()));
				}
				if (abilityJson.has("rejectionReason")) {
					ability.setRejectionReason(abilityJson.get("rejectionReason").getAsString());
				}
				if (abilityJson.has("strengthModifier")) {
					ability.setStrengthModifier(abilityJson.get("strengthModifier").getAsInt());
				}
				if (abilityJson.has("agilityModifier")) {
					ability.setAgilityModifier(abilityJson.get("agilityModifier").getAsInt());
				}
				if (abilityJson.has("intelligenceModifier")) {
					ability.setIntelligenceModifier(abilityJson.get("intelligenceModifier").getAsInt());
				}
				if (abilityJson.has("cost")) {
					ability.setCost(abilityJson.get("cost").getAsInt());
				}
				abilities.add(ability);
			}
		}

		abilityApplicationCooldowns.clear();
		if (json.has("abilityApplicationCooldowns") && json.get("abilityApplicationCooldowns").isJsonObject()) {
			JsonObject cooldownsJson = json.getAsJsonObject("abilityApplicationCooldowns");
			for (Map.Entry<String, com.google.gson.JsonElement> entry : cooldownsJson.entrySet()) {
				abilityApplicationCooldowns.put(entry.getKey(), entry.getValue().getAsLong());
			}
		}

		if (json.has("playerUUID")) {
			playerUUID = UUID.fromString(json.get("playerUUID").getAsString());
		}

		recalculateStats();
	}

	public static String toJSONString(PlayerCharacterData data) {
		return GSON.toJson(data.serializeJSON());
	}

	public static PlayerCharacterData fromJSONString(String jsonString, UUID playerUUID) {
		JsonObject json = GSON.fromJson(jsonString, JsonObject.class);
		PlayerCharacterData data = new PlayerCharacterData(playerUUID);
		data.deserializeJSON(json);
		return data;
	}
}
