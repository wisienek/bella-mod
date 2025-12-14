package net.wisienek.bellamod.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerCharacterData {

	// =========================
	// Profile (PUBLIC)
	// =========================

	private String characterName = "";
	private int age = 0;
	private String dateOfBirth = "";
	private String personality = "";
	private String appearance = "";
	private String oocNotes = "";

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
	// Skill Points (PU)
	// =========================

	private int totalSkillPoints = 0;
	private int usedSkillPoints = 0;

	// =========================
	// Abilities
	// =========================

	private final List<CharacterAbility> abilities = new ArrayList<>();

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
	// Skill Points (PU)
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
	// Core calculation logic
	// =========================

	private void recalculateStats() {
		totalStrength = baseStrength;
		totalAgility = baseAgility;
		totalIntelligence = baseIntelligence;

		usedSkillPoints = 0;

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
		tag.putInt("Age", age);
		tag.putString("DateOfBirth", dateOfBirth);
		tag.putString("Personality", personality);
		tag.putString("Appearance", appearance);
		tag.putString("OOCNotes", oocNotes);

		tag.putString("RaceId", raceId);
		tag.putString("RaceSpecialization", raceSpecialization);

		tag.putInt("BaseStrength", baseStrength);
		// Backward compatibility: also write old key
		tag.putInt("BaseConstitution", baseAgility);
		tag.putInt("BaseAgility", baseAgility);
		tag.putInt("BaseIntelligence", baseIntelligence);

		tag.putInt("TotalSkillPoints", totalSkillPoints);

		ListTag abilitiesList = new ListTag();
		for (CharacterAbility ability : abilities) {
			abilitiesList.add(ability.serializeNBT());
		}
		tag.put("Abilities", abilitiesList);

		tag.putUUID("PlayerUUID", playerUUID);
		return tag;
	}

	public void deserializeNBT(CompoundTag tag) {
		characterName = tag.getString("CharacterName");
		age = tag.getInt("Age");
		dateOfBirth = tag.getString("DateOfBirth");
		personality = tag.getString("Personality");
		appearance = tag.getString("Appearance");
		oocNotes = tag.getString("OOCNotes");

		raceId = tag.getString("RaceId");
		raceSpecialization = tag.getString("RaceSpecialization");

		baseStrength = tag.getInt("BaseStrength");
		// Backward compatibility: check for old "BaseConstitution" key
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

		playerUUID = tag.getUUID("PlayerUUID");
		recalculateStats();
	}

	public UUID getPlayerUUID() {
		return playerUUID;
	}
}
