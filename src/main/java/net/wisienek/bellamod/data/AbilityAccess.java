package net.wisienek.bellamod.data;

public enum AbilityAccess {
	OPEN,
	REQUEST,
	WHITELIST,
	BLACKLIST,
	HIDDEN;

	public static AbilityAccess fromJson(String value) {
		if (value == null || value.isBlank()) {
			return OPEN;
		}
		return switch (value.trim().toLowerCase()) {
			case "request", "na_prosbe", "na_prośbę", "per_request" -> REQUEST;
			case "whitelist", "biala_lista", "biała_lista" -> WHITELIST;
			case "blacklist", "czarna_lista" -> BLACKLIST;
			case "hidden", "ukryta", "ukryte" -> HIDDEN;
			default -> OPEN;
		};
	}

	public String toJson() {
		return name().toLowerCase();
	}
}
