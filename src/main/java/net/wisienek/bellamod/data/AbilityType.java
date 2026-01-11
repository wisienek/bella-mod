package net.wisienek.bellamod.data;

public enum AbilityType {
	OFFENSIVE, DEFENSIVE, CRAFT, SCIENCE, ADAPTATION, MAGIC, RACIAL;

	public static AbilityType fromJson(String value) {
		if (value == null || value.isBlank()) {
			return OFFENSIVE;
		}

		return switch (value.toLowerCase()) {
			case "offensive", "ofensywne", "combat" -> OFFENSIVE;
			case "defensive", "defensywne" -> DEFENSIVE;
			case "craft", "rzemiosło", "crafting" -> CRAFT;
			case "science", "nauka" -> SCIENCE;
			case "adaptation", "przystosowanie" -> ADAPTATION;
			case "magic", "magia" -> MAGIC;
			case "racial", "rasowe" -> RACIAL;
			default -> OFFENSIVE;
		};
	}
}
