package com.example.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * Contenu complet d'une activité, à la création comme à la modification : un élément existant
 * absent des listes est supprimé.
 */
public record ActiviteRequest(
		boolean pta,

		@NotNull(message = "L'année est obligatoire.")
		Integer annee,

		/** Ignoré à la création si l'utilisateur connecté a un service. */
		Integer idService,

		/** Obligatoire pour une activité du PTA, ignoré sinon. */
		Integer idObjectif,

		@NotBlank(message = "La désignation est obligatoire.")
		@Size(max = 255, message = "La désignation ne doit pas dépasser 255 caractères.")
		String designation,

		@NotNull(message = "Le type d'activité est obligatoire.")
		Integer idType,

		Integer idSite,

		@NotNull(message = "La priorité est obligatoire.")
		Integer idPriorite,

		@NotNull(message = "La liste des sous-activités est obligatoire.")
		List<@Valid @NotNull SousActivite> sousActivites,

		@NotNull(message = "La liste des résultats intermédiaires est obligatoire.")
		List<@Valid @NotNull Resultat> resultats,

		@NotNull(message = "La liste des indicateurs est obligatoire.")
		List<@NotNull Integer> idsIndicateurs) {

	/** L'identifiant est absent pour un nouvel élément. */
	public record SousActivite(
			Integer id,

			@NotBlank(message = "La désignation de chaque sous-activité est obligatoire.")
			@Size(max = 255, message = "La désignation d'une sous-activité ne doit pas dépasser 255 caractères.")
			String designation,

			@NotNull(message = "La date de début de chaque sous-activité est obligatoire.")
			LocalDate dateDebutPrevue,

			@NotNull(message = "La date de fin de chaque sous-activité est obligatoire.")
			LocalDate dateFinPrevue) {
	}

	/** L'identifiant est absent pour un nouvel élément. */
	public record Resultat(
			Integer id,

			@NotBlank(message = "La désignation de chaque résultat intermédiaire est obligatoire.")
			@Size(max = 255, message = "Un résultat intermédiaire ne doit pas dépasser 255 caractères.")
			String designation) {
	}

}
