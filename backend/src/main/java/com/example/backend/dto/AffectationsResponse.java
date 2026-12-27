package com.example.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Affectations des activités validées, regroupées par service. */
public record AffectationsResponse(List<ServiceAffectation> services) {

	public record ServiceAffectation(Integer id, String nom, List<ReferentielsResponse.Option> utilisateurs,
			List<ActiviteAffectation> activites) {
	}

	public record ActiviteAffectation(Integer id, String code, String designation, Integer idResponsable,
			String responsable, Integer idSuppleant, String suppleant, List<Integer> idsParticipants,
			boolean confirmee, LocalDateTime dateConfirmation, boolean peutAffecterInitial,
			boolean peutGererAffectation, boolean peutAffecterSousActivites, boolean peutModifierResponsables,
			List<SousActiviteAffectation> sousActivites) {
	}

	public record SousActiviteAffectation(Integer id, String code, String designation,
			List<Integer> idsParticipants) {
	}

}
