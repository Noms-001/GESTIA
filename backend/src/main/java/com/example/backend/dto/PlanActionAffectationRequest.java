package com.example.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PlanActionAffectationRequest(Integer idResponsable, Integer idSuppleant,
		@NotNull List<@NotNull Integer> idsParticipants) {
}
