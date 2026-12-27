package com.example.backend.dto;

import java.time.LocalDate;

public record PlanActionOption(Integer id, String code, String designation,
		LocalDate dateDebutPrevue, LocalDate dateFinPrevue) {
}
