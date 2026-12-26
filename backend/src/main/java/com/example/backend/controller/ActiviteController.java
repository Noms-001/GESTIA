package com.example.backend.controller;

import com.example.backend.dto.ActiviteRequest;
import com.example.backend.dto.ActiviteResponse;
import com.example.backend.dto.ActiviteResumeResponse;
import com.example.backend.dto.ChangementPrioriteRequest;
import com.example.backend.dto.FiltreActivites;
import com.example.backend.dto.ListeActivitesResponse;
import com.example.backend.dto.NumeroResponse;
import com.example.backend.dto.ReferentielsActiviteResponse;
import com.example.backend.service.ActiviteService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/activites")
@RequiredArgsConstructor
public class ActiviteController {

	private final ActiviteService activiteService;

	@GetMapping("/referentiels")
	public ReferentielsActiviteResponse listerReferentiels(Authentication authentification) {
		return activiteService.listerReferentiels(authentification.getName());
	}

	@GetMapping("/prochain-numero")
	public NumeroResponse prochainNumero(@RequestParam Integer idService, @RequestParam int annee,
			@RequestParam(required = false) Integer idObjectif, Authentication authentification) {
		return activiteService.prochainNumero(idService, annee, idObjectif, authentification.getName());
	}

	@GetMapping("/brouillons")
	public List<ActiviteResumeResponse> listerBrouillons(Authentication authentification) {
		return activiteService.listerBrouillons(authentification.getName());
	}

	@GetMapping
	public ListeActivitesResponse lister(FiltreActivites filtre, @RequestParam(defaultValue = "0") int page,
			Authentication authentification) {
		return activiteService.lister(filtre, page, authentification.getName());
	}

	@PatchMapping("/{id}/priorite")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void changerPriorite(@PathVariable Integer id, @Valid @RequestBody ChangementPrioriteRequest requete,
			Authentication authentification) {
		activiteService.changerPriorite(id, requete.idPriorite(), authentification.getName());
	}

	@GetMapping("/{id}")
	public ActiviteResponse consulter(@PathVariable Integer id, Authentication authentification) {
		return activiteService.consulter(id, authentification.getName());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ActiviteResponse creer(@Valid @RequestBody ActiviteRequest requete, Authentication authentification) {
		return activiteService.creer(requete, authentification.getName());
	}

	@PutMapping("/{id}")
	public ActiviteResponse modifier(@PathVariable Integer id, @Valid @RequestBody ActiviteRequest requete,
			Authentication authentification) {
		return activiteService.modifier(id, requete, authentification.getName());
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@PathVariable Integer id, Authentication authentification) {
		activiteService.supprimer(id, authentification.getName());
	}

}
