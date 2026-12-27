package com.example.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record SousActiviteDetailResponse(
		Integer idActivite,
		String codeActivite,
		String designationActivite,
		Integer id,
		String code,
		String designation,
		LocalDate dateDebutPrevue,
		LocalDate dateFinPrevue,
		LocalDate dateDebutReelle,
		LocalDate dateFinReelle,
		BigDecimal valeurPourcentage,
		String codeStatut,
		String statut,
		String commentaire,
		LocalDateTime dateChangement,
		String modifiePar,
		List<String> participants,
		boolean peutAjouterLivrables,
		boolean livrablesFinalises,
		List<Livrable> livrables) {

	public record Livrable(Integer id, String designation, String description, List<Fichier> fichiers) {
	}

	public record Fichier(Integer id, String nomOriginal, int version, String extension, String typeMime,
			long taille, LocalDateTime dateDepot, String deposePar) {
	}

}
