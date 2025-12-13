package net.wisienek.bellamod.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerCharacterData {

	// Profile Information (Tab 1 - Public)
	private String characterName = "";
	private int age = 0;
	private String dateOfBirth = "";
	private String personality = "";
	private String appearance = "";
	private String oocNotes = "";

	// Base Statistics (Tab 2 - Restricted)
	private int baseStrength = 10;
	private int baseAgility = 10;
	private int baseIntelligence = 10;

	// Calculated stats (base + modifiers from abilities)
	private int totalStrength = 10;
	private int totalAgility = 10;
	private int totalIntelligence = 10;

	// Skill Points System
	private int totalSkillPoints = 0;
	private int usedSkillPoints = 0;

	// Abilities list
	private final List<CharacterAbility> abilities = new ArrayList<>();

	private UUID playerUUID;

	public PlayerCharacterData (UUID playerUUID) {
		this.playerUUID = playerUUID;
	}

	// Profile getters/setters
	public String getCharacterName () { return characterName; }

	public void setCharacterName (String name) { this.characterName = name; }

	public int getAge () { return age; }

	public void setAge (int age) { this.age = age; }

	public String getDateOfBirth () { return dateOfBirth; }

	public void setDateOfBirth (String dob) { this.dateOfBirth = dob; }

	public String getPersonality () { return personality; }

	public void setPersonality (String personality) { this.personality = personality; }

	public String getAppearance () { return appearance; }

	public void setAppearance (String appearance) { this.appearance = appearance; }

	public String getOocNotes () { return oocNotes; }

	public void setOocNotes (String notes) { this.oocNotes = notes; }

	// Base stats getters/setters
	public int getBaseStrength () { return baseStrength; }

	public void setBaseStrength (int strength) {
		this.baseStrength = strength;
		recalculateStats();
	}

	public int getBaseAgility () { return baseAgility; }

	public void setBaseAgility (int agility) {
		this.baseAgility = agility;
		recalculateStats();
	}

	public int getBaseIntelligence () { return baseIntelligence; }

	public void setBaseIntelligence (int intelligence) {
		this.baseIntelligence = intelligence;
		recalculateStats();
	}

	// Total stats (calculated)
	public int getTotalStrength () { return totalStrength; }

	public int getTotalAgility () { return totalAgility; }

	public int getTotalIntelligence () { return totalIntelligence; }

	// Skill points
	public int getTotalSkillPoints () { return totalSkillPoints; }

	public void setTotalSkillPoints (int points) { this.totalSkillPoints = points; }

	public int getUsedSkillPoints () { return usedSkillPoints; }

	public int getAvailableSkillPoints () { return totalSkillPoints - usedSkillPoints; }

	// Abilities management
	public List<CharacterAbility> getAbilities () { return new ArrayList<>(abilities); }

	public List<CharacterAbility> getApprovedAbilities () {
		return abilities.stream().filter(a -> a.getStatus() == AbilityStatus.APPROVED).toList();
	}

	public void addAbility (CharacterAbility ability) {
		abilities.add(ability);
		if ( ability.getStatus() == AbilityStatus.APPROVED ) {
			recalculateStats();
		}
	}

	public void removeAbility (UUID abilityId) {
		abilities.removeIf(a -> a.getId().equals(abilityId));
		recalculateStats();
	}

	public CharacterAbility getAbility (UUID abilityId) {
		return abilities.stream().filter(a -> a.getId().equals(abilityId)).findFirst().orElse(null);
	}

	public void approveAbility (UUID abilityId) {
		CharacterAbility ability = getAbility(abilityId);
		if ( ability != null ) {
			ability.setStatus(AbilityStatus.APPROVED);
			recalculateStats();
		}
	}

	public void rejectAbility (UUID abilityId, String reason) {
		CharacterAbility ability = getAbility(abilityId);
		if ( ability != null ) {
			ability.setStatus(AbilityStatus.REJECTED);
			ability.setRejectionReason(reason);
		}
	}

	/**
	 * Recalculates total stats based on base stats and approved ability modifiers
	 */
	private void recalculateStats () {
		totalStrength = baseStrength;
		totalAgility = baseAgility;
		totalIntelligence = baseIntelligence;
		usedSkillPoints = 0;

		for ( CharacterAbility ability : abilities ) {
			if ( ability.getStatus() == AbilityStatus.APPROVED ) {
				totalStrength += ability.getStrengthModifier();
				totalAgility += ability.getAgilityModifier();
				totalIntelligence += ability.getIntelligenceModifier();
				usedSkillPoints += ability.getCost();
			}
		}
	}

	// NBT Serialization
	public CompoundTag serializeNBT () {
		CompoundTag tag = new CompoundTag();

		// Profile
		tag.putString("CharacterName", characterName);
		tag.putInt("Age", age);
		tag.putString("DateOfBirth", dateOfBirth);
		tag.putString("Personality", personality);
		tag.putString("Appearance", appearance);
		tag.putString("OOCNotes", oocNotes);

		// Base stats
		tag.putInt("BaseStrength", baseStrength);
		tag.putInt("BaseAgility", baseAgility);
		tag.putInt("BaseIntelligence", baseIntelligence);

		// Skill points
		tag.putInt("TotalSkillPoints", totalSkillPoints);

		// Abilities
		ListTag abilitiesList = new ListTag();
		for ( CharacterAbility ability : abilities ) {
			abilitiesList.add(ability.serializeNBT());
		}
		tag.put("Abilities", abilitiesList);

		tag.putUUID("PlayerUUID", playerUUID);

		return tag;
	}

	public void deserializeNBT (CompoundTag tag) {
		// Profile
		characterName = tag.getString("CharacterName");
		age = tag.getInt("Age");
		dateOfBirth = tag.getString("DateOfBirth");
		personality = tag.getString("Personality");
		appearance = tag.getString("Appearance");
		oocNotes = tag.getString("OOCNotes");

		// Base stats
		baseStrength = tag.getInt("BaseStrength");
		baseAgility = tag.getInt("BaseAgility");
		baseIntelligence = tag.getInt("BaseIntelligence");

		// Skill points
		totalSkillPoints = tag.getInt("TotalSkillPoints");

		// Abilities
		abilities.clear();
		ListTag abilitiesList = tag.getList("Abilities", Tag.TAG_COMPOUND);
		for ( int i = 0; i < abilitiesList.size(); i++ ) {
			CharacterAbility ability = new CharacterAbility();
			ability.deserializeNBT(abilitiesList.getCompound(i));
			abilities.add(ability);
		}

		playerUUID = tag.getUUID("PlayerUUID");

		recalculateStats();
	}

	public UUID getPlayerUUID () {
		return playerUUID;
	}
}