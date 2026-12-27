package com.example.backend.controller;

import com.example.backend.dto.NotificationsResponse;
import com.example.backend.service.NotificationService;
import com.example.backend.service.ValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pro/notifications")
@RequiredArgsConstructor
public class NotificationController {

	private final NotificationService notificationService;

	private final ValidationService validationService;

	@GetMapping
	public NotificationsResponse lister(Authentication authentification) {
		String matricule = authentification.getName();
		return new NotificationsResponse(notificationService.lister(matricule),
				notificationService.compterNonLues(matricule), validationService.estDecideur(matricule),
				validationService.compterAValider(matricule));
	}

	/** Sans identifiant, toutes les notifications sont marquées comme lues. */
	@PostMapping("/lecture")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void marquerLues(@RequestParam(required = false) Integer id, Authentication authentification) {
		notificationService.marquerLues(authentification.getName(), id);
	}

}
