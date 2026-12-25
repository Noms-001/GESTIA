package com.example.backend.security;

import java.util.Locale;

/** Espaces de l'application : chacun a ses propres sessions, sans accès à l'autre. */
public enum Espace {

	PRO("REFRESH"),

	ADMIN("REFRESH_ADMIN");

	private final String typeToken;

	Espace(String typeToken) {
		this.typeToken = typeToken;
	}

	public static Espace depuisChemin(String chemin) {
		return valueOf(chemin.toUpperCase(Locale.ROOT));
	}

	/** Segment d'URL, identique dans l'API et dans le frontend. */
	public String chemin() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Code du type de jeton de renouvellement dans la table type_token. */
	public String typeToken() {
		return typeToken;
	}

	public String autorite() {
		return "ESPACE_" + name();
	}

}
