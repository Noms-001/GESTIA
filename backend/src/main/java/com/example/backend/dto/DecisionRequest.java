package com.example.backend.dto;

import com.example.backend.model.DecisionValidation;
import jakarta.validation.constraints.NotNull;

/** {@code idValidation} est la demande affichée : elle a pu être traitée entre-temps. */
public record DecisionRequest(
		@NotNull(message = "La demande de validation est obligatoire.")
		Integer idValidation,

		@NotNull(message = "La décision est obligatoire.")
		DecisionValidation decision,

		String commentaire) {
}
