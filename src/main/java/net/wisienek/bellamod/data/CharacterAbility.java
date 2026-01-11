package net.wisienek.bellamod.data;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/**
 * Represents a character ability/skill with stat modifiers.
 * Only Strength, Agility and Intelligence are supported.
 */
public class CharacterAbility {

	private UUID id;
	private String templateId;

	private String customName;
	private String customDescription;

	private int level; // 1–5
	private AbilityType type;
	private AbilityStatus status;
	private String rejectionReason;

	// === Stat modifiers (ONLY 3) ===
	private int strengthModifier;
	private int agilityModifier;
	private int intelligenceModifier;

	// Skill Points cost (AP - Ability Points)
	private int cost;

	public CharacterAbility() {
		this.id = UUID.randomUUID();
		this.status = AbilityStatus.PENDING;
		this.type = AbilityType.OFFENSIVE;

		this.templateId = "";
		this.customName = "";
		this.customDescription = "";
		this.rejectionReason = "";

		this.level = 1;

		this.strengthModifier = 0;
		this.agilityModifier = 0;
		this.intelligenceModifier = 0;

		this.cost = 0;
	}

	public CharacterAbility(String templateId) {
		this();
		this.templateId = templateId;
	}

	// =========================
	// Identity
	// =========================

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id != null ? id : UUID.randomUUID();
	}

	public String getTemplateId() {
		return templateId;
	}

	public void setTemplateId(String templateId) {
		this.templateId = templateId;
	}

	// =========================
	// Display data
	// =========================

	public String getCustomName() {
		return customName;
	}

	public void setCustomName(String name) {
		this.customName = name;
	}

	public String getCustomDescription() {
		return customDescription;
	}

	public void setCustomDescription(String description) {
		this.customDescription = description;
	}

	public AbilityType getType() {
		return type;
	}

	public void setType(AbilityType type) {
		this.type = type;
	}

	// =========================
	// Level & status
	// =========================

	public int getLevel() {
		return level;
	}

	public void setLevel(int level) {
		this.level = Math.max(1, Math.min(5, level));
	}

	public AbilityStatus getStatus() {
		return status;
	}

	public void setStatus(AbilityStatus status) {
		this.status = status;
	}

	public boolean isApproved() {
		return status == AbilityStatus.APPROVED;
	}

	public boolean isPending() {
		return status == AbilityStatus.PENDING;
	}

	// =========================
	// Rejection
	// =========================

	public String getRejectionReason() {
		return rejectionReason;
	}

	public void setRejectionReason(String reason) {
		this.rejectionReason = reason;
	}

	// =========================
	// Stat modifiers
	// =========================

	public int getStrengthModifier() {
		return strengthModifier;
	}

	public void setStrengthModifier(int modifier) {
		this.strengthModifier = modifier;
	}

	public int getAgilityModifier() {
		return agilityModifier;
	}

	public void setAgilityModifier(int modifier) {
		this.agilityModifier = modifier;
	}

	public int getIntelligenceModifier() {
		return intelligenceModifier;
	}

	public void setIntelligenceModifier(int modifier) {
		this.intelligenceModifier = modifier;
	}

	// =========================
	// Skill Points (AP - Ability Points)
	// =========================

	public int getCost() {
		return cost;
	}

	public void setCost(int cost) {
		this.cost = Math.max(0, cost);
	}

	// =========================
	// NBT
	// =========================

	public CompoundTag serializeNBT() {
		CompoundTag tag = new CompoundTag();

		tag.putUUID("Id", id);
		tag.putString("TemplateId", templateId);
		tag.putString("CustomName", customName);
		tag.putString("CustomDescription", customDescription);
		tag.putString("Type", type.name());

		tag.putInt("Level", level);
		tag.putString("Status", status.name());
		tag.putString("RejectionReason", rejectionReason);

		tag.putInt("StrengthModifier", strengthModifier);
		tag.putInt("AgilityModifier", agilityModifier);
		tag.putInt("IntelligenceModifier", intelligenceModifier);

		tag.putInt("Cost", cost);

		return tag;
	}

	public void deserializeNBT(CompoundTag tag) {
		id = tag.getUUID("Id");
		templateId = tag.getString("TemplateId");
		customName = tag.getString("CustomName");
		customDescription = tag.getString("CustomDescription");
		type = tag.contains("Type") ? AbilityType.valueOf(tag.getString("Type")) : AbilityType.OFFENSIVE;

		level = tag.getInt("Level");
		status = AbilityStatus.valueOf(tag.getString("Status"));
		rejectionReason = tag.getString("RejectionReason");

		strengthModifier = tag.getInt("StrengthModifier");
		// Backward compatibility: check for old "ConstitutionModifier" key
		if (tag.contains("ConstitutionModifier")) {
			agilityModifier = tag.getInt("ConstitutionModifier");
		} else {
			agilityModifier = tag.contains("AgilityModifier") ? tag.getInt("AgilityModifier") : 0;
		}

		intelligenceModifier = tag.getInt("IntelligenceModifier");

		cost = tag.getInt("Cost");
	}

	@Override
	public String toString() {
		String name = customName.isEmpty() ? templateId : customName;
		return String.format("%s (Level %d) [%s | STR %+d, AGI %+d, INT %+d | AP %d]", name, level, status,
				strengthModifier, agilityModifier, intelligenceModifier, cost);
	}
}
