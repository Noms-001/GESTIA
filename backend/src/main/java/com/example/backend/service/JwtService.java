package com.example.backend.service;

import com.example.backend.model.Utilisateur;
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

	private final SecretKey cle;

	private final long dureeValiditeMs;

	public JwtService(@Value("${jwt.secret}") String secret,
			@Value("${jwt.access-token-expiration}") long dureeValiditeMs) {
		this.cle = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		this.dureeValiditeMs = dureeValiditeMs;
	}

	public String generer(Utilisateur utilisateur) {
		Instant maintenant = Instant.now();
		return Jwts.builder()
			.subject(String.valueOf(utilisateur.getId()))
			.claim(CLAIM_MATRICULE, utilisateur.getMatricule())
			.issuedAt(Date.from(maintenant))
			.expiration(Date.from(maintenant.plusMillis(dureeValiditeMs)))
			.signWith(cle)
			.compact();
	}

	/** Retourne le matricule si la signature et la date d'expiration sont valides. */
	public Optional<String> extraireMatricule(String jeton) {
		try {
			Claims claims = Jwts.parser().verifyWith(cle).build().parseSignedClaims(jeton).getPayload();
			return Optional.ofNullable(claims.get(CLAIM_MATRICULE, String.class));
		}
		catch (JwtException | IllegalArgumentException exception) {
			return Optional.empty();
		}
	}

}
