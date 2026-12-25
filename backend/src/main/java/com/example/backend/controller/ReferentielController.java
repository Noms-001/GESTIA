package com.example.backend.controller;

import com.example.backend.dto.ReferentielsResponse;
import com.example.backend.service.ReferentielService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/referentiels")
@RequiredArgsConstructor
public class ReferentielController {

	private final ReferentielService referentielService;

	@GetMapping
	public ReferentielsResponse lister() {
		return referentielService.lister();
	}

}
