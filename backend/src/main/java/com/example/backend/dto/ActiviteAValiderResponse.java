package com.example.backend.dto;

import java.time.LocalDateTime;

/** Ligne de la liste des activités à valider. */
public record ActiviteAValiderResponse(Integer id, String code, String reference, String designation, String type,
		String service, PrioriteResponse priorite, String demandeur, LocalDateTime dateDemande, boolean retournee,
		String commentaire, EtapesCircuit etapes, DemandeResponse demande) {
}
