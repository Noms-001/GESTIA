package com.example.backend.dto;

import com.example.backend.model.DecisionValidation;
import com.example.backend.model.Validation;
import java.time.LocalDateTime;

/** Passage d'une activité par une étape de son circuit. */
public record ValidationResponse(Integer id, String etape, DecisionValidation decision, String demandeur,
		LocalDateTime dateDemande, String decideur, LocalDateTime dateDecision, String commentaire) {

	public static ValidationResponse depuis(Validation validation) {
		return new ValidationResponse(validation.getId(), validation.getEtape().getDesignation(),
				validation.getDecision(), validation.getDemandeur().nomComplet(), validation.getDateDemande(),
				validation.getDecideur() == null ? null : validation.getDecideur().nomComplet(),
				validation.getDateDecision(), validation.getCommentaire());
	}

}
