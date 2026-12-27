package com.example.backend.dto;

import com.example.backend.dto.ReferentielsResponse.Option;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Détail d'une activité principale. Les droits sont ceux de l'utilisateur connecté ;
 * {@code demande} est nulle s'il ne peut pas agir sur elle. {@code validationDirecte} : la
 * soumission par un créateur décideur final valide l'activité.
 */
public record ActiviteResponse(Integer id, String code, String reference, String designation, boolean pta, int annee,
		StatutActuel statut, boolean modifiable,
		boolean supprimable, boolean soumissible, boolean validationDirecte, Option service, ObjectifResponse objectif, Option type, Option site,
		PrioriteResponse priorite, LocalDate dateDebutPrevue, LocalDate dateFinPrevue, String creePar,
		LocalDateTime dateCreation,
		List<SousActivite> sousActivites, List<Resultat> resultats, List<IndicateurResponse> indicateurs,
		EtapesCircuit etapes, List<ValidationResponse> validations, DemandeResponse demande) {

	public record StatutActuel(String code, String libelle) {
	}

	public record SousActivite(Integer id, String code, String designation, String codeStatut, String statut,
			LocalDate dateDebutPrevue,
			LocalDate dateFinPrevue, LocalDate dateDebutReelle, LocalDate dateFinReelle) {
	}

	public record Resultat(Integer id, String designation) {
	}

}
