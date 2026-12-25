package com.example.backend.service;

import com.example.backend.dto.ConnexionRequest;
import com.example.backend.dto.ConnexionResponse;
import com.example.backend.dto.UtilisateurConnecteResponse;
import com.example.backend.exception.CompteBloqueException;
import com.example.backend.exception.IdentifiantsInvalidesException;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.Espace;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private final UtilisateurRepository utilisateurRepository;

	private final TentativeConnexionService tentativeConnexionService;

	private final MotDePasseOublieService motDePasseOublieService;

	private final TokenAuthService tokenAuthService;

	private final JwtService jwtService;

	private final PasswordEncoder passwordEncoder;

	/** Comparé quand le compte est absent ou inactif, pour un temps de réponse équivalent. */
	private final String hashFactice;

	public AuthService(UtilisateurRepository utilisateurRepository,
			TentativeConnexionService tentativeConnexionService, MotDePasseOublieService motDePasseOublieService,
			TokenAuthService tokenAuthService, JwtService jwtService, PasswordEncoder passwordEncoder) {
		this.utilisateurRepository = utilisateurRepository;
		this.tentativeConnexionService = tentativeConnexionService;
		this.motDePasseOublieService = motDePasseOublieService;
		this.tokenAuthService = tokenAuthService;
		this.jwtService = jwtService;
		this.passwordEncoder = passwordEncoder;
		this.hashFactice = passwordEncoder.encode(UUID.randomUUID().toString());
	}

	/** Session ouverte : la réponse JSON et le jeton destiné au cookie HttpOnly. */
	public record Session(ConnexionResponse reponse, String jetonRenouvellement) {
	}

	// Sans noRollbackFor, l'exception annulerait l'enregistrement de l'échec.
	@Transactional(noRollbackFor = { IdentifiantsInvalidesException.class, CompteBloqueException.class })
	public Session connecter(ConnexionRequest requete, Espace espace) {
		Utilisateur utilisateur = utilisateurRepository.findByMatriculePourConnexion(requete.matricule().trim())
			.filter(Utilisateur::isActif)
			.orElse(null);
		if (utilisateur == null) {
			passwordEncoder.matches(requete.motDePasse(), hashFactice);
			throw new IdentifiantsInvalidesException();
		}

		// Le mot de passe reçu par email est accepté même si le compte est bloqué.
		if (!motDePasseOublieService.activer(utilisateur, requete.motDePasse())) {
			verifierMotDePasseActuel(utilisateur, requete.motDePasse());
		}

		tentativeConnexionService.reinitialiser(utilisateur);
		utilisateur.setDateDerniereConnexion(LocalDateTime.now());
		return new Session(construireReponse(utilisateur, espace), tokenAuthService.creer(utilisateur, espace));
	}

	@Transactional(readOnly = true)
	public ConnexionResponse rafraichir(String jetonRenouvellement, Espace espace) {
		return construireReponse(tokenAuthService.trouverUtilisateur(jetonRenouvellement, espace), espace);
	}

	@Transactional
	public void deconnecter(String jetonRenouvellement, Espace espace) {
		tokenAuthService.revoquer(jetonRenouvellement, espace);
	}

	private void verifierMotDePasseActuel(Utilisateur utilisateur, String motDePasse) {
		tentativeConnexionService.verifierBlocage(utilisateur);

		String hash = utilisateur.getMotDePasse();
		if (hash == null || !passwordEncoder.matches(motDePasse, hash)) {
			tentativeConnexionService.enregistrerEchec(utilisateur);
			throw new IdentifiantsInvalidesException();
		}
	}

	private ConnexionResponse construireReponse(Utilisateur utilisateur, Espace espace) {
		return new ConnexionResponse(jwtService.generer(utilisateur, espace),
				UtilisateurConnecteResponse.depuis(utilisateur));
	}

}
