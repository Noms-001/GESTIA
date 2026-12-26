package com.example.backend.dto;

import com.example.backend.dto.ReferentielsResponse.Option;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Détail d'une activité principale. */
public record ActiviteResponse(Integer id, String code, String reference, String designation, boolean pta, int annee,
		StatutActuel statut, boolean modifiable, Option service, ObjectifResponse objectif, Option type, Option site,
		PrioriteResponse priorite, LocalDate dateDebutPrevue, LocalDate dateFinPrevue, String creePar, LocalDateTime dateCreation,
		List<SousActivite> sousActivites, List<Resultat> resultats, List<IndicateurResponse> indicateurs) {

	public record StatutActuel(String code, String libelle) {
	}

	public record SousActivite(Integer id, String code, String designation, LocalDate dateDebutPrevue,
			LocalDate dateFinPrevue) {
	}

	public record Resultat(Integer id, String designation) {
	}

}
