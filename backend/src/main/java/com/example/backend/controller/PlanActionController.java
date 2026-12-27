package com.example.backend.controller;

import com.example.backend.dto.PlanActionRequest;
import com.example.backend.dto.PlanActionResponse;
import com.example.backend.dto.PlanActionCodeResponse;
import com.example.backend.dto.SignalementResponse.ListeSignalements;
import com.example.backend.service.PlanActionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/plans-actions")
@RequiredArgsConstructor
public class PlanActionController {

	private final PlanActionService planActionService;

	@GetMapping("/prochain-code")
	public PlanActionCodeResponse prochainCode() {
		return new PlanActionCodeResponse(planActionService.prochainCode());
	}

	@GetMapping("/origines")
	public ListeSignalements rechercherOrigines(@RequestParam(defaultValue = "") String recherche,
			Authentication authentification) {
		return planActionService.rechercherOrigines(recherche, authentification.getName());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public PlanActionResponse creer(@Valid @RequestBody PlanActionRequest requete,
			Authentication authentification) {
		return planActionService.creer(requete, authentification.getName());
	}
}
