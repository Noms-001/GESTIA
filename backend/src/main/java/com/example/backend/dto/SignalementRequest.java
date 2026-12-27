package com.example.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SignalementRequest(
		@NotBlank(message = "Le type de signalement est obligatoire.")
		String type,
		@NotBlank(message = "La désignation du signalement est obligatoire.")
		@Size(max = 255, message = "La désignation ne peut pas dépasser 255 caractères.")
		String designation,
		String description,
		@NotNull(message = "L'activité concernée est obligatoire.")
		Integer idActivite) {
}
