package com.example.backend.service;

import com.example.backend.exception.SessionInvalideException;
import com.example.backend.model.TokenAuth;
import com.example.backend.model.TypeToken;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.TokenAuthRepository;
import com.example.backend.repository.TypeTokenRepository;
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

/** Gère les jetons de renouvellement. À appeler dans la transaction de {@link AuthService}. */
@Service
public class TokenAuthService {

	private static final String TYPE_REFRESH = "REFRESH";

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
	public String creer(Utilisateur utilisateur) {
		TypeToken type = typeTokenRepository.findByCode(TYPE_REFRESH)
			.orElseThrow(() -> new IllegalStateException(
					"Type de jeton " + TYPE_REFRESH + " absent de la table type_token (voir data.sql)"));

		byte[] octets = new byte[TAILLE_JETON_OCTETS];
		generateur.nextBytes(octets);
		String valeur = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);

		LocalDateTime maintenant = LocalDateTime.now();
		TokenAuth token = new TokenAuth();
		token.setToken(calculerEmpreinte(valeur));
		token.setTypeToken(type);
		token.setUtilisateur(utilisateur);
		token.setDateCreation(maintenant);
		token.setDateExpiration(maintenant.plus(dureeValidite));
		tokenAuthRepository.save(token);
		return valeur;
	}

	public Utilisateur trouverUtilisateur(String valeur) {
		return trouverValide(valeur).map(TokenAuth::getUtilisateur)
			.filter(Utilisateur::isActif)
			.orElseThrow(SessionInvalideException::new);
	}

	public void revoquer(String valeur) {
		trouverValide(valeur).ifPresent(token -> token.setDateUtilisation(LocalDateTime.now()));
	}

	private Optional<TokenAuth> trouverValide(String valeur) {
		if (valeur == null || valeur.isBlank()) {
			return Optional.empty();
		}
		return tokenAuthRepository.findByTokenAndTypeTokenCode(calculerEmpreinte(valeur), TYPE_REFRESH)
			.filter(token -> token.getDateUtilisation() == null)
			.filter(token -> token.getDateExpiration() != null
					&& token.getDateExpiration().isAfter(LocalDateTime.now()));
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
