package net.wisienek.bellamod.data;

import net.minecraft.nbt.CompoundTag;

public class AbilityTemplate {
	private String id;
	private String name;
	private String description;
	private AbilityCategory category;

	// Base modifiers per level
	private int strengthPerLevel;
	private int agilityPerLevel;
	private int intelligencePerLevel;

	private int baseCost;
	private int costPerLevel;

	public AbilityTemplate (String id, String name, AbilityCategory category) {
		this.id = id;
		this.name = name;
		this.category = category;
		this.description = "";
	}

	public AbilityTemplate () {
		this("", "", AbilityCategory.COMBAT);
	}

	// Getters and setters
	public String getId () { return id; }

	public void setId (String id) { this.id = id; }

	public String getName () { return name; }

	public void setName (String name) { this.name = name; }

	public String getDescription () { return description; }

	public void setDescription (String description) { this.description = description; }

	public AbilityCategory getCategory () { return category; }

	public void setCategory (AbilityCategory category) { this.category = category; }

	public int getStrengthPerLevel () { return strengthPerLevel; }

	public void setStrengthPerLevel (int value) { this.strengthPerLevel = value; }

	public int getAgilityPerLevel () { return agilityPerLevel; }

	public void setAgilityPerLevel (int value) { this.agilityPerLevel = value; }

	public int getIntelligencePerLevel () { return intelligencePerLevel; }

	public void setIntelligencePerLevel (int value) { this.intelligencePerLevel = value; }

	public int getBaseCost () { return baseCost; }

	public void setBaseCost (int cost) { this.baseCost = cost; }

	public int getCostPerLevel () { return costPerLevel; }

	public void setCostPerLevel (int cost) { this.costPerLevel = cost; }

	/**
	 * Calculate total cost for a given level
	 */
	public int calculateCost (int level) {
		return baseCost + ( costPerLevel * ( level - 1 ) );
	}

	/**
	 * Calculate strength modifier for a given level
	 */
	public int calculateStrengthModifier (int level) {
		return strengthPerLevel * level;
	}

	/**
	 * Calculate agility modifier for a given level
	 */
	public int calculateAgilityModifier (int level) {
		return agilityPerLevel * level;
	}

	/**
	 * Calculate intelligence modifier for a given level
	 */
	public int calculateIntelligenceModifier (int level) {
		return intelligencePerLevel * level;
	}

	/**
	 * Create a CharacterAbility from this template at specified level
	 */
	public CharacterAbility createAbility (int level) {
		CharacterAbility ability = new CharacterAbility(this.id);
		ability.setCustomName(this.name);
		ability.setCustomDescription(this.description);
		ability.setLevel(level);
		ability.setStrengthModifier(calculateStrengthModifier(level));
		ability.setAgilityModifier(calculateAgilityModifier(level));
		ability.setIntelligenceModifier(calculateIntelligenceModifier(level));
		ability.setCost(calculateCost(level));
		return ability;
	}

	// NBT Serialization
	public CompoundTag serializeNBT () {
		CompoundTag tag = new CompoundTag();

		tag.putString("Id", id);
		tag.putString("Name", name);
		tag.putString("Description", description);
		tag.putString("Category", category.name());

		tag.putInt("StrengthPerLevel", strengthPerLevel);
		tag.putInt("AgilityPerLevel", agilityPerLevel);
		tag.putInt("IntelligencePerLevel", intelligencePerLevel);

		tag.putInt("BaseCost", baseCost);
		tag.putInt("CostPerLevel", costPerLevel);

		return tag;
	}

	public void deserializeNBT (CompoundTag tag) {
		id = tag.getString("Id");
		name = tag.getString("Name");
		description = tag.getString("Description");
		category = AbilityCategory.valueOf(tag.getString("Category"));

		strengthPerLevel = tag.getInt("StrengthPerLevel");
		agilityPerLevel = tag.getInt("AgilityPerLevel");
		intelligencePerLevel = tag.getInt("IntelligencePerLevel");

		baseCost = tag.getInt("BaseCost");
		costPerLevel = tag.getInt("CostPerLevel");
	}

	@Override
	public String toString () {
		return String.format("%s [%s]", name, category);
	}
}