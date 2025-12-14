package net.wisienek.bellamod.data.parser;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityType;

public final class AbilityTemplateParser {

	private AbilityTemplateParser() {
	}

	public static AbilityTemplate parse(
			ResourceLocation id, JsonObject json) {
		AbilityTemplate template = new AbilityTemplate();

		template.setId(id.toString());
		template.setName(json.get("name").getAsString());
		template.setDescription(json.get("description").getAsString());

		template.setType(AbilityType.fromJson(json.get("type").getAsString()));

		JsonObject modifiers = json.getAsJsonObject("modifiers");
		template.setStrengthPerLevel(modifiers.get("strength_per_level").getAsInt());
		if (modifiers.has("constitution_per_level") && !modifiers.has("agility_per_level")) {
			template.setAgilityPerLevel(modifiers.get("constitution_per_level").getAsInt());
		} else {
			template.setAgilityPerLevel(modifiers.get("agility_per_level").getAsInt());
		}
		template.setIntelligencePerLevel(modifiers.get("intelligence_per_level").getAsInt());

		JsonObject cost = json.getAsJsonObject("cost");
		template.setBaseCost(cost.get("base").getAsInt());
		template.setCostPerLevel(cost.get("per_level").getAsInt());

		return template;
	}
}
