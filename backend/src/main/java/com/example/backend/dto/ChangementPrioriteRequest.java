package com.example.backend.dto;

import jakarta.validation.constraints.NotNull;

public record ChangementPrioriteRequest(
		@NotNull(message = "La priorité est obligatoire.")
		Integer idPriorite) {
}
