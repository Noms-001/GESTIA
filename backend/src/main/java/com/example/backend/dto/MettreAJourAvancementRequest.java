package com.example.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record MettreAJourAvancementRequest(
		@NotNull(message = "L'avancement est obligatoire.")
		@DecimalMin(value = "0.00", message = "L'avancement doit être compris entre 0 et 100 %.")
		@DecimalMax(value = "100.00", message = "L'avancement doit être compris entre 0 et 100 %.")
		@Digits(integer = 3, fraction = 2, message = "L'avancement ne peut comporter que deux décimales.")
		BigDecimal valeurPourcentage,
		@NotBlank(message = "Le commentaire est obligatoire pour mettre à jour l'avancement.")
		String commentaire) {
}
