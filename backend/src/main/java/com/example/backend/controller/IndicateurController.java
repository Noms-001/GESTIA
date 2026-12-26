package com.example.backend.controller;

import com.example.backend.dto.IndicateurResponse;
import com.example.backend.service.IndicateurService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/indicateurs")
@RequiredArgsConstructor
public class IndicateurController {

	private final IndicateurService indicateurService;

	@GetMapping
	public List<IndicateurResponse> lister() {
		return indicateurService.lister();
	}

}
