package com.example.backend.dto;

import java.util.List;

public record SignalementDetailResponse(Integer id, String code, String type, String designation,
		List<SignalementActiviteLieeResponse> activites) {
}
