package net.wisienek.bellamod.data;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/**
 * Represents a character ability/skill with modifiers
 */
public class CharacterAbility {

	private UUID id;
	private String templateId;
	private String customName;
	private String customDescription;
	private int level;
	private AbilityStatus status;
	private String rejectionReason;

	private int strengthModifier;
	private int agilityModifier;
	private int intelligenceModifier;

	private int cost;

	public CharacterAbility () {
		this.id = UUID.randomUUID();
		this.status = AbilityStatus.PENDING;
		this.customName = "";
		this.customDescription = "";
		this.templateId = "";
		this.level = 1;
		this.rejectionReason = "";
		this.strengthModifier = 0;
		this.agilityModifier = 0;
		this.intelligenceModifier = 0;
		this.cost = 0;
	}

	public CharacterAbility (String templateId) {
		this();
		this.templateId = templateId;
	}

	public UUID getId () {
		return id;
	}

	public String getTemplateId () {
		return templateId;
	}

	public void setTemplateId (String templateId) {
		this.templateId = templateId;
	}

	public String getCustomName () {
		return customName;
	}

	public void setCustomName (String name) {
		this.customName = name;
	}

	public String getCustomDescription () {
		return customDescription;
	}

	public void setCustomDescription (String description) {
		this.customDescription = description;
	}

	public int getLevel () {
		return level;
	}

	public void setLevel (int level) {
		this.level = Math.max(1, Math.min(5, level));
	}

	public AbilityStatus getStatus () {
		return status;
	}

	public void setStatus (AbilityStatus status) {
		this.status = status;
	}

	public String getRejectionReason () {
		return rejectionReason;
	}

	public void setRejectionReason (String reason) {
		this.rejectionReason = reason;
	}

	public int getStrengthModifier () {
		return strengthModifier;
	}

	public void setStrengthModifier (int modifier) {
		this.strengthModifier = modifier;
	}

	public int getAgilityModifier () {
		return agilityModifier;
	}

	public void setAgilityModifier (int modifier) {
		this.agilityModifier = modifier;
	}

	public int getIntelligenceModifier () {
		return intelligenceModifier;
	}

	public void setIntelligenceModifier (int modifier) {
		this.intelligenceModifier = modifier;
	}

	public int getCost () {
		return cost;
	}

	public void setCost (int cost) {
		this.cost = cost;
	}

	public boolean isApproved () {
		return status == AbilityStatus.APPROVED;
	}

	public boolean isPending () {
		return status == AbilityStatus.PENDING;
	}

	public CompoundTag serializeNBT () {
		CompoundTag tag = new CompoundTag();

		tag.putUUID("Id", id);
		tag.putString("TemplateId", templateId != null ? templateId : "");
		tag.putString("CustomName", customName);
		tag.putString("CustomDescription", customDescription);
		tag.putInt("Level", level);
		tag.putString("Status", status.name());
		tag.putString("RejectionReason", rejectionReason);

		tag.putInt("StrengthModifier", strengthModifier);
		tag.putInt("AgilityModifier", agilityModifier);
		tag.putInt("IntelligenceModifier", intelligenceModifier);

		tag.putInt("Cost", cost);

		return tag;
	}

	public void deserializeNBT (CompoundTag tag) {
		id = tag.getUUID("Id");
		templateId = tag.getString("TemplateId");
		customName = tag.getString("CustomName");
		customDescription = tag.getString("CustomDescription");
		level = tag.getInt("Level");
		status = AbilityStatus.valueOf(tag.getString("Status"));
		rejectionReason = tag.getString("RejectionReason");

		strengthModifier = tag.getInt("StrengthModifier");
		agilityModifier = tag.getInt("AgilityModifier");
		intelligenceModifier = tag.getInt("IntelligenceModifier");

		cost = tag.getInt("Cost");
	}

	@Override
	public String toString () {
		return String.format("%s (Level %d) [%s]", customName.isEmpty() ? templateId : customName, level, status);
	}
}