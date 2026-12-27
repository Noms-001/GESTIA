package com.example.backend.dto;

import java.time.LocalDate;
import java.util.List;

public record PlanActionDetailResponse(Integer id, String code, String designation,
		LocalDate dateDebutPrevue, LocalDate dateFinPrevue, List<SignalementOption> origines,
		PlanActionSuiviItem suivi, List<PlanActionHistorique> historique) {
}
