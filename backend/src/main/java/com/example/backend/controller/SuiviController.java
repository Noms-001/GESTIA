package com.example.backend.controller;

import com.example.backend.dto.MettreAJourAvancementRequest;
import com.example.backend.dto.SuiviResponse;
import com.example.backend.service.SuiviService;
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
@RequestMapping("/api/pro/suivi")
@RequiredArgsConstructor
public class SuiviController {

	private final SuiviService suiviService;

	@GetMapping
	public SuiviResponse lister(Authentication authentification) {
		return suiviService.lister(authentification.getName());
	}

	@PostMapping("/{idActivite}/sous-activites/{idSousActivite}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void mettreAJour(@PathVariable Integer idActivite, @PathVariable Integer idSousActivite,
			@Valid @RequestBody MettreAJourAvancementRequest requete, Authentication authentification) {
		suiviService.mettreAJour(idActivite, idSousActivite, requete, authentification.getName());
	}

}
