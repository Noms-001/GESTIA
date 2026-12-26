package com.example.backend.dto;

/** Demande en cours et décisions ouvertes à l'utilisateur connecté ; le créateur ne peut que la retourner. */
public record DemandeResponse(Integer idValidation, boolean peutValider, boolean peutRejeter, boolean peutRetourner) {
}
