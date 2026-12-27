package com.example.backend.dto;

import java.util.List;

public record SignalementListeResponse(List<SignalementOption> signalements, int page, int pages, long total) {
}
