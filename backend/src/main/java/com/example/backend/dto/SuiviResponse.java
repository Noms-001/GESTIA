package com.example.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record SuiviResponse(List<ActiviteSuivi> activites) {

	public record ActiviteSuivi(Integer id, String code, String designation, String codeStatut, String statut,
			String priorite, LocalDate dateDebutPrevue, int sousActivitesTerminees, int nombreSousActivites,
			List<SousActiviteSuivi> sousActivites) {
	}

	public record SousActiviteSuivi(Integer id, String code, String designation, LocalDate dateDebutPrevue,
			LocalDate dateFinPrevue, LocalDate dateDebutReelle, LocalDate dateFinReelle,
			BigDecimal valeurPourcentage, String codeStatut, String statut, String commentaire,
			LocalDateTime dateChangement, String modifiePar) {
	}

}
