package com.example.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Affectations de l'activité principale à enregistrer lors de sa confirmation. */
public record ConfirmerAffectationRequest(Integer idResponsable, Integer idSuppleant,
		@NotNull List<@NotNull Integer> idsParticipants) {

}
