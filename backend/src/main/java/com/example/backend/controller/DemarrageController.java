package com.example.backend.controller;

import com.example.backend.dto.DemarragesResponse;
import com.example.backend.service.DemarrageService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/demarrages")
@RequiredArgsConstructor
public class DemarrageController {

	private final DemarrageService demarrageService;

	@GetMapping
	public DemarragesResponse lister(Authentication authentification) {
		return demarrageService.lister(authentification.getName());
	}

	@PostMapping("/{idActivite}/demarrage")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void demarrer(@PathVariable Integer idActivite, Authentication authentification) {
		demarrageService.demarrer(idActivite, authentification.getName());
	}

	@PostMapping("/{idActivite}/sous-activites/{idSousActivite}/demarrage")
	@ResponseStatus(HttpStatus.OK)
	public LocalDate demarrerSousActivite(@PathVariable Integer idActivite, @PathVariable Integer idSousActivite,
			Authentication authentification) {
		return demarrageService.demarrerSousActivite(idActivite, idSousActivite, authentification.getName());
	}

}
