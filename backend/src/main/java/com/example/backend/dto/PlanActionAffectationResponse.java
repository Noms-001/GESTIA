package com.example.backend.dto;

import com.example.backend.dto.ReferentielsResponse.Option;
import java.util.List;

public record PlanActionAffectationResponse(List<Option> utilisateurs, List<Affectation> affectations,
		boolean peutGerer) {

	public record Affectation(String codeRole, Integer idUtilisateur, String nomComplet) {
	}
}
