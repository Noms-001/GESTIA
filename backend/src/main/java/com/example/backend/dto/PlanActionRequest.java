package com.example.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record PlanActionRequest(
		@NotBlank(message = "La désignation du plan d'action est obligatoire.")
		@Size(max = 255, message = "La désignation ne peut pas dépasser 255 caractères.")
		String designation,
		@NotNull(message = "La date de début prévue est obligatoire.")
		LocalDate dateDebutPrevue,
		@NotNull(message = "La date de fin prévue est obligatoire.")
		LocalDate dateFinPrevue,
		@NotEmpty(message = "Ajoutez au moins une origine au plan d'action.")
		List<@NotNull @Positive(message = "L'identifiant de chaque origine doit être positif.") Integer> idsOrigines) {
}
