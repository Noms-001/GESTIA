package com.example.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreationUtilisateurRequest(
		@NotBlank(message = "Le matricule est obligatoire.")
		@Size(max = 50, message = "Le matricule ne doit pas dépasser 50 caractères.")
		String matricule,

		@NotBlank(message = "Le nom est obligatoire.")
		@Size(max = 250, message = "Le nom ne doit pas dépasser 250 caractères.")
		String nom,

		@NotBlank(message = "Le prénom est obligatoire.")
		@Size(max = 250, message = "Le prénom ne doit pas dépasser 250 caractères.")
		String prenom,

		@NotBlank(message = "L'email est obligatoire.")
		@Email(message = "L'email n'est pas valide.")
		@Size(max = 100, message = "L'email ne doit pas dépasser 100 caractères.")
		String email,

		@Size(max = 20, message = "Le téléphone ne doit pas dépasser 20 caractères.")
		String telephone,

		@NotNull(message = "Le poste est obligatoire.")
		Integer idPoste,

		Integer idDepartement,

		Integer idService) {
}
