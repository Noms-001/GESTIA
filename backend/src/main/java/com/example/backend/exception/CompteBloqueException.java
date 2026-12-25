package com.example.backend.exception;

import java.time.Duration;
import lombok.Getter;

@Getter
public class CompteBloqueException extends RuntimeException {

	private final long secondesRestantes;

	public CompteBloqueException(Duration dureeRestante) {
		super(construireMessage(dureeRestante));
		this.secondesRestantes = Math.max(1, dureeRestante.toSeconds());
	}

	private static String construireMessage(Duration dureeRestante) {
		long minutes = Math.max(1, (dureeRestante.toSeconds() + 59) / 60);
		return "Compte temporairement bloqué après trop d'échecs. Réessayez dans " + minutes
				+ (minutes > 1 ? " minutes." : " minute.");
	}

}
