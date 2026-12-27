package com.example.backend.dto;

import java.util.List;

public record PlanActionListeResponse(List<PlanActionOption> plansAction, int page, int pages, long total,
		long totalGeneral, List<NombreParStatut> statuts) {

	public record NombreParStatut(String code, String libelle, long nombre) {
	}
}
