package com.example.backend.service;

import com.example.backend.exception.CompteBloqueException;
import com.example.backend.model.Utilisateur;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Compte les échecs de connexion et gère le blocage temporaire. À appeler dans la
 * transaction de {@link AuthService}, qui verrouille l'utilisateur.
 */
@Service
@RequiredArgsConstructor
public class TentativeConnexionService {

	private static final String CODE_MAX_TENTATIVES = "AUTH_MAX_TENTATIVES";

	private static final String CODE_DUREE_BLOCAGE = "AUTH_DUREE_BLOCAGE_MINUTES";

	private static final int MAX_TENTATIVES_PAR_DEFAUT = 3;

	private static final int DUREE_BLOCAGE_PAR_DEFAUT = 15;

	private final ParametreService parametreService;

	/** Refuse un compte encore bloqué ; un blocage terminé remet le compteur à zéro. */
	public void verifierBlocage(Utilisateur utilisateur) {
		LocalDateTime finBlocage = utilisateur.getDateFinBlocage();
		if (finBlocage == null) {
			return;
		}
		LocalDateTime maintenant = LocalDateTime.now();
		if (finBlocage.isAfter(maintenant)) {
			throw new CompteBloqueException(Duration.between(maintenant, finBlocage));
		}
		reinitialiser(utilisateur);
	}

	public void enregistrerEchec(Utilisateur utilisateur) {
		int tentatives = utilisateur.getNombreTentativesConnexion() + 1;
		utilisateur.setNombreTentativesConnexion(tentatives);

		if (tentatives >= parametreService.lireEntierPositif(CODE_MAX_TENTATIVES, MAX_TENTATIVES_PAR_DEFAUT)) {
			Duration duree = Duration
				.ofMinutes(parametreService.lireEntierPositif(CODE_DUREE_BLOCAGE, DUREE_BLOCAGE_PAR_DEFAUT));
			utilisateur.setDateFinBlocage(LocalDateTime.now().plus(duree));
			throw new CompteBloqueException(duree);
		}
	}

	public void reinitialiser(Utilisateur utilisateur) {
		utilisateur.setNombreTentativesConnexion(0);
		utilisateur.setDateFinBlocage(null);
	}

}
