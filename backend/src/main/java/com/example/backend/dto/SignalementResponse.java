package com.example.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record SignalementResponse(
		Integer id,
		String code,
		String type,
		String designation,
		LocalDateTime dateSignalement,
		String description,
		Integer idActivite,
		String codeActivite,
		String designationActivite) {

	public record CodeProposition(String code) {
	}

	public record ListeActivites(List<SignalementActiviteOption> activites) {
	}

	public record ListeSignalements(List<SignalementOption> signalements) {
	}

}
