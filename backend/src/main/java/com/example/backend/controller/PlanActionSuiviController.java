package com.example.backend.controller;

import com.example.backend.dto.PlanActionSuiviResponse;
import com.example.backend.service.PlanActionSuiviService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/suivi/plans-actions")
@RequiredArgsConstructor
public class PlanActionSuiviController {

	private final PlanActionSuiviService suiviService;

	@GetMapping
	public PlanActionSuiviResponse lister(Authentication authentification) {
		return suiviService.lister(authentification.getName());
	}
}
