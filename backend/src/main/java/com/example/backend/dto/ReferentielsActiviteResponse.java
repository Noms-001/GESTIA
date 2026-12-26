package com.example.backend.dto;

import com.example.backend.dto.ReferentielsResponse.Option;
import java.util.List;

/**
 * Listes de choix du formulaire d'une activité. {@code idServiceUtilisateur} est nul si
 * l'utilisateur doit choisir le service parmi {@code services}.
 */
public record ReferentielsActiviteResponse(List<Option> types, List<Option> sites, List<Option> services,
		List<PrioriteResponse> priorites, Integer idServiceUtilisateur, List<Integer> annees) {
}
