package net.wisienek.bellamod.data;

/**
 * Data-only ability template loaded from datapacks (JSON).
 * Supports only Strength, Constitution and Intelligence.
 */
public class AbilityTemplate {

	private String id;
	private String name;
	private String description;
	private AbilityType type;

	private int strengthPerLevel;
	private int constitutionPerLevel;
	private int intelligencePerLevel;

	private int baseCost;
	private int costPerLevel;

	public AbilityTemplate () {
		this.id = "";
		this.name = "";
		this.description = "";
		this.type = AbilityType.COMBAT;
	}

	// =========================
	// Getters / setters
	// =========================

	public String getId () {
		return id;
	}

	public void setId (String id) {
		this.id = id == null ? "" : id;
	}

	public String getName () {
		return name;
	}

	public void setName (String name) {
		this.name = name == null ? "" : name;
	}

	public String getDescription () {
		return description;
	}

	public void setDescription (String description) {
		this.description = description == null ? "" : description;
	}

	public AbilityType getType () {
		return type;
	}

	public void setType (AbilityType type) {
		this.type = type == null ? AbilityType.COMBAT : type;
	}

	public int getStrengthPerLevel () {
		return strengthPerLevel;
	}

	public void setStrengthPerLevel (int strengthPerLevel) {
		this.strengthPerLevel = strengthPerLevel;
	}

	public int getConstitutionPerLevel () {
		return constitutionPerLevel;
	}

	public void setConstitutionPerLevel (int constitutionPerLevel) {
		this.constitutionPerLevel = constitutionPerLevel;
	}

	public int getIntelligencePerLevel () {
		return intelligencePerLevel;
	}

	public void setIntelligencePerLevel (int intelligencePerLevel) {
		this.intelligencePerLevel = intelligencePerLevel;
	}

	public int getBaseCost () {
		return baseCost;
	}

	public void setBaseCost (int baseCost) {
		this.baseCost = baseCost;
	}

	public int getCostPerLevel () {
		return costPerLevel;
	}

	public void setCostPerLevel (int costPerLevel) {
		this.costPerLevel = costPerLevel;
	}

	// =========================
	// Calculations
	// =========================

	public int calculateCost (int level) {
		int l = Math.max(1, level);
		return baseCost + ( costPerLevel * ( l - 1 ) );
	}

	public int calculateStrength (int level) {
		return strengthPerLevel * Math.max(1, level);
	}

	public int calculateConstitution (int level) {
		return constitutionPerLevel * Math.max(1, level);
	}

	public int calculateIntelligence (int level) {
		return intelligencePerLevel * Math.max(1, level);
	}

	// =========================
	// Factory
	// =========================

	public CharacterAbility createAbility (int level) {
		int l = Math.max(1, Math.min(5, level));

		CharacterAbility ability = new CharacterAbility(this.id);
		ability.setCustomName(this.name);
		ability.setCustomDescription(this.description);
		ability.setLevel(l);

		ability.setType(this.type);

		ability.setStrengthModifier(calculateStrength(l));
		ability.setConstitutionModifier(calculateConstitution(l));
		ability.setIntelligenceModifier(calculateIntelligence(l));

		ability.setCost(calculateCost(l));

		return ability;
	}

	@Override
	public String toString () {
		return "AbilityTemplate{" + "id='" + id + '\'' + ", name='" + name + '\'' + ", type=" + type + '}';
	}
}
