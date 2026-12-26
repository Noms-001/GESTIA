package com.example.backend.dto;

import com.example.backend.model.Activite;
import java.time.LocalDate;

/** Ligne d'une liste d'activités. */
public record ActiviteResumeResponse(Integer id, String code, String reference, String designation, boolean pta,
		String type, String service, LocalDate dateDebutPrevue, LocalDate dateFinPrevue) {

	public static ActiviteResumeResponse depuis(Activite activite) {
		return new ActiviteResumeResponse(activite.getId(), activite.getCode(), activite.getReference(),
				activite.getDesignation(), activite.isPta(),
				activite.getType() == null ? null : activite.getType().getDesignation(),
				activite.getService().getNom(), activite.getDateDebutPrevue(), activite.getDateFinPrevue());
	}

}
