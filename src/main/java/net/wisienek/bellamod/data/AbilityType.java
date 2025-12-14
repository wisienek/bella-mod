package net.wisienek.bellamod.data;

public enum AbilityType {
	COMBAT, MAGIC, RACIAL;

	public static AbilityType fromJson (String value) {
		if ( value == null || value.isBlank() ) {
			return COMBAT;
		}

		return switch ( value.toLowerCase() ) {
			case "combat" -> COMBAT;
			case "magic" -> MAGIC;
			case "racial" -> RACIAL;
			default -> COMBAT;
		};
	}
}
