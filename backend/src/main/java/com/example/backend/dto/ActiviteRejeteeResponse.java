package com.example.backend.dto;

import java.time.LocalDateTime;

/** Activité rejetée à la dernière étape soumise par l'utilisateur connecté. */
public record ActiviteRejeteeResponse(Integer id, String code, String reference, String designation, String type,
		String service, Integer idPriorite, String codePriorite, String priorite, String etape, String prenomDecideur,
		String nomDecideur, LocalDateTime dateRejet, String motif) {
}
