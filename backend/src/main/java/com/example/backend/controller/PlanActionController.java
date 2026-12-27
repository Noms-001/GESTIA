package com.example.backend.controller;

import com.example.backend.dto.PlanActionRequest;
import com.example.backend.dto.PlanActionResponse;
import com.example.backend.dto.PlanActionCodeResponse;
import com.example.backend.dto.PlanActionDetailResponse;
import com.example.backend.dto.PlanActionListeResponse;
import com.example.backend.dto.PlanActionAffectationRequest;
import com.example.backend.dto.PlanActionAffectationResponse;
import com.example.backend.dto.MettreAJourAvancementRequest;
import com.example.backend.service.PlanActionAffectationService;
import com.example.backend.dto.SignalementResponse.ListeSignalements;
import com.example.backend.service.PlanActionService;
import com.example.backend.service.PlanActionSuiviService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/plans-actions")
@RequiredArgsConstructor
public class PlanActionController {

	private final PlanActionService planActionService;
	private final PlanActionAffectationService affectationService;
	private final PlanActionSuiviService suiviService;

	@GetMapping
	public PlanActionListeResponse lister(@RequestParam(defaultValue = "") String recherche,
			@RequestParam(defaultValue = "") String statut,
			@RequestParam(defaultValue = "0") int page, Authentication authentification) {
		return planActionService.lister(recherche, statut, page, authentification.getName());
	}

	@GetMapping("/{id}")
	public PlanActionDetailResponse consulter(@PathVariable Integer id, Authentication authentification) {
		return planActionService.consulter(id, authentification.getName());
	}

	@GetMapping("/{id}/affectations")
	public PlanActionAffectationResponse consulterAffectations(@PathVariable Integer id,
			Authentication authentification) {
		return affectationService.consulter(id, authentification.getName());
	}

	@PostMapping("/{id}/affectations")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void enregistrerAffectations(@PathVariable Integer id,
			@Valid @RequestBody PlanActionAffectationRequest requete, Authentication authentification) {
		affectationService.enregistrer(id, requete, authentification.getName());
	}

	@PutMapping("/{id}/avancement")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void mettreAJourAvancement(@PathVariable Integer id,
			@Valid @RequestBody MettreAJourAvancementRequest requete, Authentication authentification) {
		suiviService.mettreAJour(id, requete, authentification.getName());
	}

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
