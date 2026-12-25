package com.example.backend.controller;

import com.example.backend.dto.CreationUtilisateurRequest;
import com.example.backend.dto.UtilisateurResponse;
import com.example.backend.service.UtilisateurService;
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
@RequestMapping("/api/admin/utilisateurs")
@RequiredArgsConstructor
public class UtilisateurController {

	private final UtilisateurService utilisateurService;

	@GetMapping
	public List<UtilisateurResponse> lister() {
		return utilisateurService.lister();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public UtilisateurResponse creer(@Valid @RequestBody CreationUtilisateurRequest requete) {
		return utilisateurService.creer(requete);
	}

	@PostMapping("/{id}/activation")
	public UtilisateurResponse activer(@PathVariable Integer id) {
		return utilisateurService.activer(id);
	}

	@PostMapping("/{id}/desactivation")
	public UtilisateurResponse desactiver(@PathVariable Integer id, Authentication authentification) {
		return utilisateurService.desactiver(id, authentification.getName());
	}

}
