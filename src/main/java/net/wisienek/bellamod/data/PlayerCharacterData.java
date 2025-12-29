package net.wisienek.bellamod.data;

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

	private int totalSkillPoints = 0;
	private int usedSkillPoints = 0;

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
	}

	public String getRaceSpecialization() {
		return raceSpecialization;
	}

	public void setRaceSpecialization(String raceSpecialization) {
		this.raceSpecialization = raceSpecialization;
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
		return baseStrength;
	}

	public int getBaseAgility() {
		return baseAgility;
	}

	public int getBaseIntelligence() {
		return baseIntelligence;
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

	public int getTotalSkillPoints() {
		return totalSkillPoints;
	}

	public void setTotalSkillPoints(int points) {
		this.totalSkillPoints = points;
	}

	public int getUsedSkillPoints() {
		return usedSkillPoints;
	}

	public int getAvailableSkillPoints() {
		return totalSkillPoints - usedSkillPoints;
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
	 * Check if player has any pending ability requests.
	 * Used to enforce only 1 pending request at a time.
	 */
	public boolean hasAnyPendingAbility() {
		return abilities.stream()
				.anyMatch(a -> a.getStatus() == AbilityStatus.PENDING);
	}

	// =========================
	// Core calculation logic
	// =========================

	public void recalculateStats() {
		int raceBaseStrength = baseStrength;
		int raceBaseAgility = baseAgility;
		int raceBaseIntelligence = baseIntelligence;

		RaceTemplate raceTemplate = null;
		if (raceId != null && !raceId.isEmpty()) {
			raceTemplate = RaceTemplateManager.getInstance().get(raceId);
			if (raceTemplate != null) {
				raceBaseStrength = raceTemplate.getBaseStrength();
				raceBaseAgility = raceTemplate.getBaseAgility();
				raceBaseIntelligence = raceTemplate.getBaseIntelligence();
			}
		}

		totalStrength = raceBaseStrength;
		totalAgility = raceBaseAgility;
		totalIntelligence = raceBaseIntelligence;

		if (raceTemplate != null) {
			for (RaceAttribute attr : raceTemplate.getPositiveAttributes()) {
				totalStrength += attr.getStrengthBonus();
				totalAgility += attr.getAgilityBonus();
				totalIntelligence += attr.getIntelligenceBonus();
			}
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

		usedSkillPoints = 0;

		// Add modifiers from abilities
		for (CharacterAbility ability : abilities) {
			if (ability.getStatus() == AbilityStatus.APPROVED) {
				totalStrength += ability.getStrengthModifier();
				totalAgility += ability.getAgilityModifier();
				totalIntelligence += ability.getIntelligenceModifier();
				usedSkillPoints += ability.getCost();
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

		tag.putInt("BaseStrength", baseStrength);
		tag.putInt("BaseConstitution", baseAgility);
		tag.putInt("BaseAgility", baseAgility);
		tag.putInt("BaseIntelligence", baseIntelligence);

		tag.putInt("TotalSkillPoints", totalSkillPoints);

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

		baseStrength = tag.getInt("BaseStrength");
		if (tag.contains("BaseConstitution") && !tag.contains("BaseAgility")) {
			baseAgility = tag.getInt("BaseConstitution");
		} else {
			baseAgility = tag.contains("BaseAgility") ? tag.getInt("BaseAgility") : 10;
		}
		baseIntelligence = tag.getInt("BaseIntelligence");

		totalSkillPoints = tag.getInt("TotalSkillPoints");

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
}
