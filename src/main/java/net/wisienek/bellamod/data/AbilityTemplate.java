package net.wisienek.bellamod.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.wisienek.bellamod.util.TextSanitizer;

/**
 * Data-only ability template loaded from datapacks (JSON).
 * Supports only Strength, Agility and Intelligence.
 */
public class AbilityTemplate {

	private String id;
	private String name;
	private String description;
	private AbilityType type;

	private int strengthPerLevel;
	private int agilityPerLevel;
	private int intelligencePerLevel;

	private int baseCost;
	private int costPerLevel;

	private boolean isCustom = false;
	private List<UUID> whitelist = new ArrayList<>();
	private boolean whitelistMode = true;
	private int maxLevel = 5;
	private int creationMaxLevel = 3;
	private int autoApproveUpTo = 3;
	private AbilityAccess access = AbilityAccess.OPEN;

	public AbilityTemplate() {
		this.id = "";
		this.name = "";
		this.description = "";
		this.type = AbilityType.OFFENSIVE;
		this.isCustom = false;
		this.whitelist = new ArrayList<>();
	}

	public AbilityTemplate(String id, String name, String description, AbilityType type,
			int strengthPerLevel, int agilityPerLevel, int intelligencePerLevel,
			int baseCost, int costPerLevel) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.type = type;
		this.strengthPerLevel = strengthPerLevel;
		this.agilityPerLevel = agilityPerLevel;
		this.intelligencePerLevel = intelligencePerLevel;
		this.baseCost = baseCost;
		this.costPerLevel = costPerLevel;
	}

	public AbilityTemplate copy() {
		AbilityTemplate copy = new AbilityTemplate();
		copy.setId(id);
		copy.setName(name);
		copy.setDescription(description);
		copy.setType(type);
		copy.setStrengthPerLevel(strengthPerLevel);
		copy.setAgilityPerLevel(agilityPerLevel);
		copy.setIntelligencePerLevel(intelligencePerLevel);
		copy.setBaseCost(baseCost);
		copy.setCostPerLevel(costPerLevel);
		copy.setCustom(isCustom);
		copy.setWhitelist(whitelist);
		copy.setWhitelistMode(whitelistMode);
		copy.setMaxLevel(maxLevel);
		copy.setCreationMaxLevel(creationMaxLevel);
		copy.setAutoApproveUpTo(autoApproveUpTo);
		copy.setAccess(access);
		return copy;
	}

	public static final Codec<AbilityTemplate> CODEC = RecordCodecBuilder.create(instance -> {
		Codec<int[]> modifiersCodec = RecordCodecBuilder.create(modifiers -> modifiers.group(
				Codec.INT.fieldOf("strength_per_level").orElse(0).forGetter(i -> i[0]),
				Codec.INT.fieldOf("agility_per_level").orElse(0).forGetter(i -> i[1]),
				Codec.INT.fieldOf("intelligence_per_level").orElse(0).forGetter(i -> i[2]))
				.apply(modifiers, (s, a, i) -> new int[] { s, a, i }));

		Codec<int[]> costCodec = RecordCodecBuilder.create(cost -> cost.group(
				Codec.INT.fieldOf("base").orElse(1).forGetter(i -> i[0]),
				Codec.INT.fieldOf("per_level").orElse(1).forGetter(i -> i[1]))
				.apply(cost, (b, p) -> new int[] { b, p }));

		return instance.group(
				Codec.STRING.fieldOf("id").forGetter(AbilityTemplate::getId),
				Codec.STRING.fieldOf("name").forGetter(AbilityTemplate::getName),
				Codec.STRING.fieldOf("description").orElse("").forGetter(AbilityTemplate::getDescription),
				Codec.STRING.fieldOf("type").xmap(AbilityType::fromJson, Enum::name)
						.forGetter(AbilityTemplate::getType),
				modifiersCodec.fieldOf("modifiers").forGetter(t -> new int[] {
						t.getStrengthPerLevel(), t.getAgilityPerLevel(), t.getIntelligencePerLevel()
				}),
				costCodec.fieldOf("cost").forGetter(t -> new int[] {
						t.getBaseCost(), t.getCostPerLevel()
				}),
				Codec.BOOL.optionalFieldOf("custom", false).forGetter(AbilityTemplate::isCustom),
				Codec.STRING.listOf().optionalFieldOf("whitelist", List.of())
						.forGetter(t -> t.getWhitelist().stream().map(UUID::toString).toList()),
				Codec.BOOL.optionalFieldOf("whitelist_mode", true).forGetter(AbilityTemplate::isWhitelistMode),
				Codec.INT.optionalFieldOf("max_level", 5).forGetter(AbilityTemplate::getMaxLevel),
				Codec.INT.optionalFieldOf("creation_max_level", 3).forGetter(AbilityTemplate::getCreationMaxLevel),
				Codec.INT.optionalFieldOf("auto_approve_up_to", 3).forGetter(AbilityTemplate::getAutoApproveUpTo),
				Codec.STRING.optionalFieldOf("access", "open")
						.xmap(AbilityAccess::fromJson, AbilityAccess::toJson)
						.forGetter(AbilityTemplate::getAccess))
				.apply(instance, (id, name, description, type, modifiers, cost, isCustom, whitelist, whitelistMode,
						maxLevel, creationMaxLevel, autoApproveUpTo, access) -> {
					AbilityTemplate template = new AbilityTemplate();
					template.setId(id);
					template.setName(name);
					template.setDescription(description);
					template.setType(type);
					template.setStrengthPerLevel(modifiers[0]);
					template.setAgilityPerLevel(modifiers[1]);
					template.setIntelligencePerLevel(modifiers[2]);
					template.setBaseCost(cost[0]);
					template.setCostPerLevel(cost[1]);
					template.setCustom(isCustom);
					template.setWhitelist(TextSanitizer.parseUuidList(whitelist));
					template.setWhitelistMode(whitelistMode);
					template.setMaxLevel(maxLevel);
					template.setCreationMaxLevel(creationMaxLevel);
					template.setAutoApproveUpTo(autoApproveUpTo);
					template.setAccess(access);
					return template;
				});
	});

	// =========================
	// Getters / setters
	// =========================

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id == null ? "" : id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name == null ? "" : name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description == null ? "" : description;
	}

	public AbilityType getType() {
		return type;
	}

	public void setType(AbilityType type) {
		this.type = type == null ? AbilityType.OFFENSIVE : type;
	}

	public int getStrengthPerLevel() {
		return strengthPerLevel;
	}

	public void setStrengthPerLevel(int strengthPerLevel) {
		this.strengthPerLevel = strengthPerLevel;
	}

	public int getAgilityPerLevel() {
		return agilityPerLevel;
	}

	public void setAgilityPerLevel(int agilityPerLevel) {
		this.agilityPerLevel = agilityPerLevel;
	}

	public int getIntelligencePerLevel() {
		return intelligencePerLevel;
	}

	public void setIntelligencePerLevel(int intelligencePerLevel) {
		this.intelligencePerLevel = intelligencePerLevel;
	}

	public int getBaseCost() {
		return baseCost;
	}

	public void setBaseCost(int baseCost) {
		this.baseCost = baseCost;
	}

	public int getCostPerLevel() {
		return costPerLevel;
	}

	public void setCostPerLevel(int costPerLevel) {
		this.costPerLevel = costPerLevel;
	}

	public boolean isCustom() {
		return isCustom;
	}

	public void setCustom(boolean isCustom) {
		this.isCustom = isCustom;
	}

	public List<UUID> getWhitelist() {
		return new ArrayList<>(whitelist);
	}

	public void setWhitelist(List<UUID> whitelist) {
		this.whitelist = whitelist != null ? new ArrayList<>(whitelist) : new ArrayList<>();
	}

	public boolean isWhitelistMode() {
		return whitelistMode;
	}

	public void setWhitelistMode(boolean whitelistMode) {
		this.whitelistMode = whitelistMode;
	}

	public int getMaxLevel() {
		return AbilityAccessRules.clampLevel(maxLevel, 1, 5);
	}

	public void setMaxLevel(int maxLevel) {
		this.maxLevel = AbilityAccessRules.clampLevel(maxLevel, 1, 5);
	}

	public int getCreationMaxLevel() {
		return AbilityAccessRules.clampLevel(creationMaxLevel, 0, getMaxLevel());
	}

	public void setCreationMaxLevel(int creationMaxLevel) {
		this.creationMaxLevel = AbilityAccessRules.clampLevel(creationMaxLevel, 0, 5);
	}

	public int getAutoApproveUpTo() {
		return AbilityAccessRules.clampLevel(autoApproveUpTo, 0, getMaxLevel());
	}

	public void setAutoApproveUpTo(int autoApproveUpTo) {
		this.autoApproveUpTo = AbilityAccessRules.clampLevel(autoApproveUpTo, 0, 5);
	}

	public AbilityAccess getAccess() {
		return access != null ? access : AbilityAccess.OPEN;
	}

	public void setAccess(AbilityAccess access) {
		this.access = access != null ? access : AbilityAccess.OPEN;
	}

	public boolean alwaysRequiresApproval() {
		return AbilityAccessRules.alwaysRequiresApproval(getAccess(), !whitelist.isEmpty(), whitelistMode);
	}

	public boolean needsApproval(int level) {
		return AbilityAccessRules.needsApproval(getAccess(), !whitelist.isEmpty(), whitelistMode, getAutoApproveUpTo(),
				level);
	}

	public int effectiveAutoApproveUpTo() {
		return alwaysRequiresApproval() ? 0 : getAutoApproveUpTo();
	}

	public boolean isVisibleToPlayers() {
		return AbilityAccessRules.isVisibleToPlayers(getAccess());
	}

	public boolean isAvailableAtCreation() {
		return isVisibleToPlayers() && getCreationMaxLevel() > 0;
	}

	public void addToWhitelist(UUID uuid) {
		if (uuid != null && !whitelist.contains(uuid)) {
			whitelist.add(uuid);
		}
	}

	public void removeFromWhitelist(UUID uuid) {
		whitelist.remove(uuid);
	}

	public boolean isWhitelisted(UUID uuid) {
		return AbilityAccessRules.isAllowed(getAccess(), whitelist.isEmpty(), whitelistMode,
				uuid != null && whitelist.contains(uuid), uuid != null);
	}

	// =========================
	// Calculations
	// =========================

	public int calculateCost(int level) {
		int l = Math.max(1, level);
		return baseCost + (costPerLevel * (l - 1));
	}

	public int calculateStrength(int level) {
		return strengthPerLevel * Math.max(1, level);
	}

	public int calculateAgility(int level) {
		return agilityPerLevel * Math.max(1, level);
	}

	public int calculateIntelligence(int level) {
		return intelligencePerLevel * Math.max(1, level);
	}

	// =========================
	// Factory
	// =========================

	public CharacterAbility createAbility(int level) {
		int l = AbilityAccessRules.clampLevel(level, 1, getMaxLevel());

		CharacterAbility ability = new CharacterAbility(this.id);
		ability.setCustomName(this.name);
		ability.setCustomDescription(this.description);
		ability.setLevel(l);

		ability.setType(this.type);

		ability.setStrengthModifier(calculateStrength(l));
		ability.setAgilityModifier(calculateAgility(l));
		ability.setIntelligenceModifier(calculateIntelligence(l));

		ability.setCost(calculateCost(l));

		return ability;
	}

	@Override
	public String toString() {
		return "AbilityTemplate{" + "id='" + id + '\'' + ", name='" + name + '\'' + ", type=" + type + '}';
	}
}
