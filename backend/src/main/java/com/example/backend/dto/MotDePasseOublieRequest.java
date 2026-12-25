package com.example.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MotDePasseOublieRequest(
		@NotBlank(message = "Le matricule est obligatoire.")
		@Size(max = 50, message = "Le matricule ne doit pas dépasser 50 caractères.")
		String matricule) {
}
