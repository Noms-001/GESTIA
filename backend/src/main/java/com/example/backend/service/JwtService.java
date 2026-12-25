package com.example.backend.service;

import com.example.backend.model.Utilisateur;
import com.example.backend.security.Espace;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

	private static final String CLAIM_MATRICULE = "matricule";

	private static final String CLAIM_ESPACE = "espace";

	private final SecretKey cle;

	private final long dureeValiditeMs;

	public JwtService(@Value("${jwt.secret}") String secret,
			@Value("${jwt.access-token-expiration}") long dureeValiditeMs) {
		this.cle = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		this.dureeValiditeMs = dureeValiditeMs;
	}

	public record Identite(String matricule, Espace espace) {
	}

	/** Le jeton n'est valable que dans l'espace indiqué. */
	public String generer(Utilisateur utilisateur, Espace espace) {
		Instant maintenant = Instant.now();
		return Jwts.builder()
			.subject(String.valueOf(utilisateur.getId()))
			.claim(CLAIM_MATRICULE, utilisateur.getMatricule())
			.claim(CLAIM_ESPACE, espace.name())
			.issuedAt(Date.from(maintenant))
			.expiration(Date.from(maintenant.plusMillis(dureeValiditeMs)))
			.signWith(cle)
			.compact();
	}

	/** Retourne l'identité si la signature, l'expiration et l'espace sont valides. */
	public Optional<Identite> extraireIdentite(String jeton) {
		try {
			Claims claims = Jwts.parser().verifyWith(cle).build().parseSignedClaims(jeton).getPayload();
			String matricule = claims.get(CLAIM_MATRICULE, String.class);
			String espace = claims.get(CLAIM_ESPACE, String.class);
			if (matricule == null || espace == null) {
				return Optional.empty();
			}
			return Optional.of(new Identite(matricule, Espace.valueOf(espace)));
		}
		catch (JwtException | IllegalArgumentException exception) {
			return Optional.empty();
		}
	}

}
