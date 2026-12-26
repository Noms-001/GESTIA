package com.example.backend.dto;

import java.util.List;

/**
 * Page de la liste des activités. {@code statuts} compte les activités par statut selon tous
 * les filtres sauf le statut ; {@code annees} et {@code objectifs} proposent ceux qui ont
 * des activités.
 */
public record ListeActivitesResponse(List<ActiviteSuiviResponse> activites, int page, int pages, long resultats,
		List<NombreParStatut> statuts, List<Integer> annees, List<ObjectifResponse> objectifs) {

	public record NombreParStatut(String code, String libelle, long nombre) {
	}

}
