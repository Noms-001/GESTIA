package com.example.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Participants ajoutés par le responsable ou son suppléant à l'activité principale. */
public record AjouterParticipantsRequest(@NotNull List<@NotNull Integer> idsParticipants) {

}
