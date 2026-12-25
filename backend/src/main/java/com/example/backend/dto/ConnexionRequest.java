package com.example.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConnexionRequest(
		@NotBlank(message = "Le matricule est obligatoire.")
		@Size(max = 50, message = "Le matricule ne doit pas dépasser 50 caractères.")
		String matricule,

		@NotBlank(message = "Le mot de passe est obligatoire.")
		@Size(max = 255, message = "Le mot de passe ne doit pas dépasser 255 caractères.")
		String motDePasse) {

	/** Évite que le mot de passe apparaisse dans les logs. */
	@Override
	public String toString() {
		return "ConnexionRequest[matricule=" + matricule + "]";
	}

}
