package com.example.backend.controller;

import com.example.backend.dto.SignalementActiviteOption;
import com.example.backend.dto.SignalementDetailResponse;
import com.example.backend.dto.SignalementListeResponse;
import com.example.backend.dto.LierSignalementRequest;
import com.example.backend.dto.SignalementRequest;
import com.example.backend.dto.SignalementResponse.ListeSignalements;
import com.example.backend.dto.SignalementResponse;
import com.example.backend.dto.SignalementResponse.CodeProposition;
import com.example.backend.dto.SignalementResponse.ListeActivites;
import com.example.backend.service.SignalementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/signalements")
@RequiredArgsConstructor
public class SignalementController {

	private final SignalementService signalementService;

	@GetMapping
	public SignalementListeResponse lister(@RequestParam(defaultValue = "") String recherche,
			@RequestParam(defaultValue = "0") int page, Authentication authentification) {
		return signalementService.lister(recherche, page, authentification.getName());
	}

	@GetMapping("/{idOrigine}")
	public SignalementDetailResponse consulter(@PathVariable Integer idOrigine,
			Authentication authentification) {
		return signalementService.consulter(idOrigine, authentification.getName());
	}

	@GetMapping("/prochain-code")
	public CodeProposition prochainCode(@RequestParam String type) {
		return new CodeProposition(signalementService.prochainCode(type));
	}

	@GetMapping("/activites")
	public ListeActivites rechercherActivites(@RequestParam(defaultValue = "") String recherche,
			Authentication authentification) {
		return signalementService.rechercherActivites(recherche, authentification.getName());
	}

	@GetMapping("/existants")
	public ListeSignalements rechercherExistants(@RequestParam(defaultValue = "") String recherche,
			Authentication authentification) {
		return signalementService.rechercherExistants(recherche, authentification.getName());
	}

	@GetMapping("/activites/{id}")
	public SignalementActiviteOption consulterActivite(@PathVariable Integer id, Authentication authentification) {
		return signalementService.consulterActivite(id, authentification.getName());
	}

	@PostMapping("/{idOrigine}/activites/{idActivite}")
	public SignalementResponse lierExistant(@PathVariable Integer idOrigine, @PathVariable Integer idActivite,
			@RequestBody(required = false) LierSignalementRequest requete, Authentication authentification) {
		return signalementService.lierExistant(idOrigine, idActivite,
				requete == null ? null : requete.description(), authentification.getName());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public SignalementResponse declarer(@Valid @RequestBody SignalementRequest requete,
			Authentication authentification) {
		return signalementService.declarer(requete, authentification.getName());
	}

}
