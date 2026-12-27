package com.example.backend.dto;

import com.example.backend.model.Activite;
import java.time.LocalDate;

/** Activité créée par l'utilisateur et pas encore validée. */
public record ActiviteResumeResponse(Integer id, String code, String reference, String designation, boolean pta,
		String type, String service, LocalDate dateDebutPrevue, LocalDate dateFinPrevue, String codeStatut,
		String statut, boolean modifiable, boolean supprimable, boolean soumissible, boolean validationDirecte, String motif,
		EtapesCircuit etapes, DemandeResponse demande) {

	public static ActiviteResumeResponse depuis(Activite activite, boolean modifiable, boolean supprimable,
			boolean soumissible, boolean validationDirecte, String motif, EtapesCircuit etapes,
			DemandeResponse demande) {
		return new ActiviteResumeResponse(activite.getId(), activite.getCode(), activite.getReference(),
				activite.getDesignation(), activite.isPta(),
				activite.getType() == null ? null : activite.getType().getDesignation(),
				activite.getService().getNom(), activite.getDateDebutPrevue(), activite.getDateFinPrevue(),
				activite.statutActuel().getCode(), activite.statutActuel().getLibelle(), modifiable, supprimable, soumissible,
				validationDirecte, motif, etapes, demande);
	}

}
