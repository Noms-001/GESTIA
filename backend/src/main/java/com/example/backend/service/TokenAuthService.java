package com.example.backend.service;

import com.example.backend.exception.SessionInvalideException;
import com.example.backend.model.TokenAuth;
import com.example.backend.model.TypeToken;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.TokenAuthRepository;
import com.example.backend.repository.TypeTokenRepository;
import com.example.backend.security.Espace;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Gère les jetons de renouvellement et les mots de passe temporaires. À appeler dans la
 * transaction de {@link AuthService} ou de {@link MotDePasseOublieService}.
 */
@Service
public class TokenAuthService {

	private static final String TYPE_MOT_DE_PASSE = "MOT_DE_PASSE_TEMPORAIRE";

	private static final int TAILLE_JETON_OCTETS = 32;

	private final TokenAuthRepository tokenAuthRepository;

	private final TypeTokenRepository typeTokenRepository;

	private final Duration dureeValidite;

	private final SecureRandom generateur = new SecureRandom();

	public TokenAuthService(TokenAuthRepository tokenAuthRepository, TypeTokenRepository typeTokenRepository,
			@Value("${jwt.refresh-token-expiration}") long dureeValiditeMs) {
		this.tokenAuthRepository = tokenAuthRepository;
		this.typeTokenRepository = typeTokenRepository;
		this.dureeValidite = Duration.ofMillis(dureeValiditeMs);
	}

	/** Enregistre un nouveau jeton et retourne sa valeur en clair, à remettre au navigateur. */
	public String creer(Utilisateur utilisateur, Espace espace) {
		byte[] octets = new byte[TAILLE_JETON_OCTETS];
		generateur.nextBytes(octets);
		String valeur = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);

		enregistrer(utilisateur, espace.typeToken(), calculerEmpreinte(valeur), dureeValidite);
		return valeur;
	}

	public Utilisateur trouverUtilisateur(String valeur, Espace espace) {
		return trouverValide(valeur, espace).map(TokenAuth::getUtilisateur)
			.filter(Utilisateur::isActif)
			.orElseThrow(SessionInvalideException::new);
	}

	public void revoquer(String valeur, Espace espace) {
		trouverValide(valeur, espace).ifPresent(token -> token.setDateUtilisation(LocalDateTime.now()));
	}

	/** Ferme les sessions de l'utilisateur dans tous les espaces. */
	public void revoquerSessions(Utilisateur utilisateur) {
		for (Espace espace : Espace.values()) {
			revoquerTous(utilisateur, espace.typeToken());
		}
	}

	/** Ferme les sessions et annule le mot de passe temporaire éventuel. */
	public void revoquerTousLesAcces(Utilisateur utilisateur) {
		revoquerSessions(utilisateur);
		revoquerTous(utilisateur, TYPE_MOT_DE_PASSE);
	}

	/** Enregistre le hash du nouveau mot de passe ; les précédents non utilisés sont annulés. */
	public void remplacerMotDePasseTemporaire(Utilisateur utilisateur, String hash, Duration duree) {
		revoquerTous(utilisateur, TYPE_MOT_DE_PASSE);
		enregistrer(utilisateur, TYPE_MOT_DE_PASSE, hash, duree);
	}

	public Optional<TokenAuth> trouverMotDePasseTemporaire(Utilisateur utilisateur) {
		return tokenAuthRepository
			.findByUtilisateurIdAndTypeTokenCodeAndDateUtilisationIsNull(utilisateur.getId(), TYPE_MOT_DE_PASSE)
			.stream()
			.filter(this::estValide)
			.findFirst();
	}

	public boolean motDePasseTemporaireCreeDepuis(Utilisateur utilisateur, LocalDateTime date) {
		return tokenAuthRepository.existsByUtilisateurIdAndTypeTokenCodeAndDateCreationAfter(utilisateur.getId(),
				TYPE_MOT_DE_PASSE, date);
	}

	private void enregistrer(Utilisateur utilisateur, String codeType, String valeur, Duration duree) {
		TypeToken type = typeTokenRepository.findByCode(codeType)
			.orElseThrow(() -> new IllegalStateException(
					"Type de jeton " + codeType + " absent de la table type_token (voir data.sql)"));

		LocalDateTime maintenant = LocalDateTime.now();
		TokenAuth token = new TokenAuth();
		token.setToken(valeur);
		token.setTypeToken(type);
		token.setUtilisateur(utilisateur);
		token.setDateCreation(maintenant);
		token.setDateExpiration(maintenant.plus(duree));
		tokenAuthRepository.save(token);
	}

	private void revoquerTous(Utilisateur utilisateur, String codeType) {
		LocalDateTime maintenant = LocalDateTime.now();
		tokenAuthRepository
			.findByUtilisateurIdAndTypeTokenCodeAndDateUtilisationIsNull(utilisateur.getId(), codeType)
			.forEach(token -> token.setDateUtilisation(maintenant));
	}

	private Optional<TokenAuth> trouverValide(String valeur, Espace espace) {
		if (valeur == null || valeur.isBlank()) {
			return Optional.empty();
		}
		return tokenAuthRepository.findByTokenAndTypeTokenCode(calculerEmpreinte(valeur), espace.typeToken())
			.filter(this::estValide);
	}

	private boolean estValide(TokenAuth token) {
		return token.getDateUtilisation() == null && token.getDateExpiration() != null
				&& token.getDateExpiration().isAfter(LocalDateTime.now());
	}

	private String calculerEmpreinte(String valeur) {
		try {
			MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(sha256.digest(valeur.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 indisponible", exception);
		}
	}

}
