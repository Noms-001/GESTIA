package com.example.backend.dto;

import java.time.LocalDate;

/** Ligne de la liste des activités PTA ou hors PTA. */
public record ActiviteSuiviResponse(Integer id, String code, String reference, String designation, String type,
		String service, Integer idPriorite, String codeStatut, String statut, LocalDate dateDebutPrevue,
		LocalDate dateFinPrevue) {
}
