package com.example.backend.dto;

import java.time.LocalDateTime;

public record SignalementActiviteLieeResponse(
		Integer id,
		String code,
		String designation,
		LocalDateTime dateSignalement,
		String description,
		String nomDeclarant,
		String prenomDeclarant) {
}
