package com.example.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AjouterLivrablesRequest(
		boolean finaliser,
		@NotEmpty(message = "Ajoutez au moins un livrable.")
		List<@Valid Livrable> livrables) {

	public record Livrable(
			@NotBlank(message = "La désignation du livrable est obligatoire.")
			@Size(max = 250, message = "La désignation ne peut pas dépasser 250 caractères.")
			String designation,
			String description,
			@NotNull(message = "La liste des fichiers du livrable est obligatoire.")
			List<Integer> indicesFichiers) {
	}

}
