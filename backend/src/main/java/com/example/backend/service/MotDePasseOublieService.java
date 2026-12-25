package com.example.backend.service;

import com.example.backend.model.TokenAuth;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.Espace;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MotDePasseOublieService {

	private static final String CODE_VALIDITE = "AUTH_VALIDITE_MOT_DE_PASSE_MINUTES";

	private static final String CODE_DELAI = "AUTH_DELAI_MOT_DE_PASSE_MINUTES";

	private static final int VALIDITE_PAR_DEFAUT = 30;

	private static final int DELAI_PAR_DEFAUT = 2;

	private final UtilisateurRepository utilisateurRepository;

	private final TokenAuthService tokenAuthService;

	private final ParametreService parametreService;

	private final EmailService emailService;

	private final PasswordEncoder passwordEncoder;

	private final GenerateurMotDePasse generateurMotDePasse;

	/**
	 * Envoie un nouveau mot de passe par email. Asynchrone : la réponse HTTP est identique,
	 * et aussi rapide, que le matricule existe ou non. Si l'envoi échoue, la transaction est
	 * annulée et l'utilisateur peut refaire une demande aussitôt.
	 */
	@Async
	@Transactional
	public void demander(String matricule, Espace espace) {
		Utilisateur utilisateur = utilisateurRepository.findByMatriculePourConnexion(matricule.trim())
			.filter(Utilisateur::isActif)
			.orElse(null);
		if (utilisateur == null) {
			return;
		}

		Duration delai = Duration.ofMinutes(parametreService.lireEntierPositif(CODE_DELAI, DELAI_PAR_DEFAUT));
		if (tokenAuthService.motDePasseTemporaireCreeDepuis(utilisateur, LocalDateTime.now().minus(delai))) {
			return;
		}

		int validiteMinutes = parametreService.lireEntierPositif(CODE_VALIDITE, VALIDITE_PAR_DEFAUT);
		String motDePasse = generateurMotDePasse.generer();
		tokenAuthService.remplacerMotDePasseTemporaire(utilisateur, passwordEncoder.encode(motDePasse),
				Duration.ofMinutes(validiteMinutes));
		emailService.envoyerNouveauMotDePasse(utilisateur, motDePasse, validiteMinutes, espace);
	}

	/**
	 * Si le mot de passe saisi est celui reçu par email, il remplace définitivement l'ancien et
	 * les autres sessions sont fermées. À appeler dans la transaction de {@link AuthService}.
	 */
	public boolean activer(Utilisateur utilisateur, String motDePasse) {
		Optional<TokenAuth> temporaire = tokenAuthService.trouverMotDePasseTemporaire(utilisateur)
			.filter(token -> passwordEncoder.matches(motDePasse, token.getToken()));
		if (temporaire.isEmpty()) {
			return false;
		}

		LocalDateTime maintenant = LocalDateTime.now();
		utilisateur.setMotDePasse(temporaire.get().getToken());
		utilisateur.setDateModification(maintenant);
		temporaire.get().setDateUtilisation(maintenant);
		tokenAuthService.revoquerSessions(utilisateur);
		return true;
	}

}
