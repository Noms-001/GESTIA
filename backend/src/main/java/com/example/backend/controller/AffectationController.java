package com.example.backend.controller;

import com.example.backend.dto.AffectationsResponse;
import com.example.backend.dto.AjouterParticipantsRequest;
import com.example.backend.dto.AffecterSousActivitesRequest;
import com.example.backend.dto.ConfirmerAffectationRequest;
import com.example.backend.dto.ModifierResponsablesRequest;
import com.example.backend.service.AffectationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/affectations")
@RequiredArgsConstructor
public class AffectationController {

	private final AffectationService affectationService;

	@GetMapping
	public AffectationsResponse lister(Authentication authentification) {
		return affectationService.lister(authentification.getName());
	}

	@GetMapping("/{idActivite}")
	public AffectationsResponse.ServiceAffectation consulter(@PathVariable Integer idActivite,
			Authentication authentification) {
		return affectationService.consulter(idActivite, authentification.getName());
	}

	@PostMapping("/{idActivite}/confirmation")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void confirmer(@PathVariable Integer idActivite,
			@Valid @RequestBody ConfirmerAffectationRequest requete, Authentication authentification) {
		affectationService.confirmer(idActivite, requete, authentification.getName());
	}

	@PostMapping("/{idActivite}/participants")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void ajouterParticipants(@PathVariable Integer idActivite,
			@Valid @RequestBody AjouterParticipantsRequest requete, Authentication authentification) {
		affectationService.ajouterParticipants(idActivite, requete, authentification.getName());
	}

	@PostMapping("/{idActivite}/responsables")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void modifierResponsables(@PathVariable Integer idActivite,
			@Valid @RequestBody ModifierResponsablesRequest requete, Authentication authentification) {
		affectationService.modifierResponsables(idActivite, requete, authentification.getName());
	}

	@PostMapping("/{idActivite}/sous-activites")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void affecterSousActivites(@PathVariable Integer idActivite,
			@Valid @RequestBody AffecterSousActivitesRequest requete, Authentication authentification) {
		affectationService.affecterSousActivites(idActivite, requete, authentification.getName());
	}

}
