package com.example.backend.dto;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

/**
 * Critères de la liste des activités ; un critère nul ou vide n'est pas appliqué. Les dates
 * {@code du} et {@code au} retiennent les activités dont la période prévue croise la leur.
 */
public record FiltreActivites(boolean pta, String statut, Integer idPriorite, Integer idType, Integer idService,
		Integer idObjectif, Integer annee, String recherche, @DateTimeFormat(iso = ISO.DATE) LocalDate du,
		@DateTimeFormat(iso = ISO.DATE) LocalDate au) {

	public FiltreActivites {
		statut = statut == null ? "" : statut;
		recherche = recherche == null ? "" : recherche.trim();
	}

	public boolean avecPeriode() {
		return du != null || au != null;
	}

	public LocalDate debutPeriode() {
		return du == null ? LocalDate.of(1, 1, 1) : du;
	}

	public LocalDate finPeriode() {
		return au == null ? LocalDate.of(9999, 12, 31) : au;
	}

	/** Début du code des activités de l'année demandée. */
	public String debutCode() {
		return annee == null ? "" : "A-" + annee + "-";
	}

}
