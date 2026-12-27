package com.example.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** L'objectif est créé pour le département du service choisi. */
public record CreationObjectifRequest(
		@NotNull(message = "Le service est obligatoire.")
		Integer idService,

		@NotNull(message = "L'année est obligatoire.")
		Integer annee,

		@NotBlank(message = "La désignation est obligatoire.")
		String designation) {
}
