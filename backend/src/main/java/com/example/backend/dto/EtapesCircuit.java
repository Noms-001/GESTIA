package com.example.backend.dto;

/**
 * Position d'une activité dans son circuit. {@code actuelle} est nulle tant que l'activité
 * n'est pas soumise ; les trois le sont si aucun circuit n'est configuré.
 */
public record EtapesCircuit(String precedente, String actuelle, String suivante) {
}
