package com.example.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Participants à répartir sur les sous-activités par le responsable ou son suppléant. */
public record AffecterSousActivitesRequest(@NotNull List<@NotNull @Valid SousActivite> sousActivites) {

	public record SousActivite(@NotNull Integer id, @NotNull List<@NotNull Integer> idsParticipants) {
	}

}
