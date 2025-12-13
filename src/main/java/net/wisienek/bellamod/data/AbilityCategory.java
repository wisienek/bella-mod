package net.wisienek.bellamod.data;

public enum AbilityCategory {
	COMBAT("Combat", "Walka"), MAGIC("Magic", "Magia"), CRAFT("Craft", "Rzemiosło"), RACIAL("Racial", "Rasowa");

	private final String englishName;
	private final String polishName;

	AbilityCategory (String englishName, String polishName) {
		this.englishName = englishName;
		this.polishName = polishName;
	}

	public String getEnglishName () {
		return englishName;
	}

	public String getPolishName () {
		return polishName;
	}

	public String getDisplayName () {
		return polishName;
	}
}