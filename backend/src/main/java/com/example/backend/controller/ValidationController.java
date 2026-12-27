package com.example.backend.controller;

import com.example.backend.dto.ActiviteAValiderResponse;
import com.example.backend.dto.ActiviteRejeteeResponse;
import com.example.backend.dto.DecisionRequest;
import com.example.backend.service.ValidationService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/pro/activites")
@RequiredArgsConstructor
public class ValidationController {

	private final ValidationService validationService;

	@GetMapping("/a-valider")
	public List<ActiviteAValiderResponse> listerAValider(Authentication authentification) {
		return validationService.listerAValider(authentification.getName());
	}

	@GetMapping("/rejetees")
	public List<ActiviteRejeteeResponse> listerRejetees(Authentication authentification) {
		return validationService.listerRejetees(authentification.getName());
	}

	@PostMapping("/{id}/soumission")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void soumettre(@PathVariable Integer id, Authentication authentification) {
		validationService.soumettre(id, authentification.getName());
	}

	@PostMapping("/{id}/decision")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void decider(@PathVariable Integer id, @Valid @RequestBody DecisionRequest requete,
			Authentication authentification) {
		validationService.decider(id, requete, authentification.getName());
	}

}
