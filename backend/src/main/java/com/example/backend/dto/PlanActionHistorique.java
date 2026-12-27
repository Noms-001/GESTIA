package com.example.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PlanActionHistorique(LocalDateTime dateChangement, String codeStatut, String statut,
		BigDecimal valeurPourcentage, String commentaire, String modifiePar) {
}
