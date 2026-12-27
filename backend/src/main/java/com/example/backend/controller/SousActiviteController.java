package com.example.backend.controller;

import com.example.backend.dto.AjouterLivrablesRequest;
import com.example.backend.dto.SousActiviteDetailResponse;
import com.example.backend.service.LivrableService;
import com.example.backend.service.LivrableService.FichierTelechargement;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/pro/activites/{idActivite}/sous-activites/{idSousActivite}")
@RequiredArgsConstructor
public class SousActiviteController {

	private final LivrableService livrableService;

	@GetMapping
	public SousActiviteDetailResponse consulter(@PathVariable Integer idActivite,
			@PathVariable Integer idSousActivite, Authentication authentification) {
		return livrableService.consulter(idActivite, idSousActivite, authentification.getName());
	}

	@PostMapping(path = "/livrables", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public SousActiviteDetailResponse ajouterLivrables(@PathVariable Integer idActivite,
			@PathVariable Integer idSousActivite, @Valid @RequestPart("requete") AjouterLivrablesRequest requete,
			@RequestPart(value = "fichiers", required = false) List<MultipartFile> fichiers,
			Authentication authentification) {
		return livrableService.ajouter(idActivite, idSousActivite, requete, fichiers, authentification.getName());
	}

	@GetMapping("/livrables/fichiers/{idFichier}")
	public ResponseEntity<Resource> telecharger(@PathVariable Integer idActivite,
			@PathVariable Integer idSousActivite, @PathVariable Integer idFichier,
			Authentication authentification) {
		FichierTelechargement fichier = livrableService.telecharger(
				idActivite, idSousActivite, idFichier, authentification.getName());
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_OCTET_STREAM)
				.contentLength(fichier.taille())
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(fichier.nomOriginal(), StandardCharsets.UTF_8).build()
								.toString())
				.header("X-Content-Type-Options", "nosniff")
				.body(fichier.contenu());
	}

}
