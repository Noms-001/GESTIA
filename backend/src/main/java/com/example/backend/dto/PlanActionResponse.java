package com.example.backend.dto;

import java.time.LocalDate;
import java.util.List;

public record PlanActionResponse(Integer id, String code, String designation, LocalDate dateDebutPrevue,
		LocalDate dateFinPrevue, List<Integer> idsOrigines) {
}
