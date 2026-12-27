package com.example.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PlanActionSuiviItem(Integer id, String code, String designation, LocalDate dateDebutPrevue,
		LocalDate dateFinPrevue, String codeStatut, String statut, BigDecimal valeurPourcentage,
		String commentaire, LocalDateTime dateChangement, String modifiePar) {
}
