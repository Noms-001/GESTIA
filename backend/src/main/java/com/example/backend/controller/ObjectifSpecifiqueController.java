package com.example.backend.controller;

import com.example.backend.dto.CreationObjectifRequest;
import com.example.backend.dto.NumeroResponse;
import com.example.backend.dto.ObjectifResponse;
import com.example.backend.service.ObjectifSpecifiqueService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/pro/objectifs-specifiques")
@RequiredArgsConstructor
public class ObjectifSpecifiqueController {

	private final ObjectifSpecifiqueService objectifSpecifiqueService;

	@GetMapping
	public List<ObjectifResponse> lister(@RequestParam Integer idService, @RequestParam int annee) {
		return objectifSpecifiqueService.lister(idService, annee);
	}

	@GetMapping("/prochain-code")
	public NumeroResponse prochainCode(@RequestParam Integer idService, @RequestParam int annee) {
		return objectifSpecifiqueService.prochainCode(idService, annee);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ObjectifResponse creer(@Valid @RequestBody CreationObjectifRequest requete,
			Authentication authentification) {
		return objectifSpecifiqueService.creer(requete, authentification.getName());
	}

}
																																																																																																																																																																																			