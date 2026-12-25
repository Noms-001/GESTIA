package com.example.backend.controller;

import com.example.backend.dto.ConnexionRequest;
import com.example.backend.dto.ConnexionResponse;
import com.example.backend.dto.MotDePasseOublieRequest;
import com.example.backend.service.AuthService;
import com.example.backend.service.MotDePasseOublieService;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private static final String COOKIE_SESSION = "gestia_session";

	private final AuthService authService;

	private final MotDePasseOublieService motDePasseOublieService;

	private final Duration dureeSession;

	private final boolean cookieSecurise;

	public AuthController(AuthService authService, MotDePasseOublieService motDePasseOublieService,
			@Value("${jwt.refresh-token-expiration}") long dureeSessionMs,
			@Value("${app.auth.cookie-secure}") boolean cookieSecurise) {
		this.authService = authService;
		this.motDePasseOublieService = motDePasseOublieService;
		this.dureeSession = Duration.ofMillis(dureeSessionMs);
		this.cookieSecurise = cookieSecurise;
	}

	@PostMapping("/connexion")
	public ResponseEntity<ConnexionResponse> connecter(@Valid @RequestBody ConnexionRequest requete) {
		AuthService.Session session = authService.connecter(requete);
		return ResponseEntity.ok()
			.header(HttpHeaders.SET_COOKIE, construireCookie(session.jetonRenouvellement(), dureeSession))
			.body(session.reponse());
	}

	@PostMapping("/rafraichir")
	public ConnexionResponse rafraichir(@CookieValue(name = COOKIE_SESSION, required = false) String jeton) {
		return authService.rafraichir(jeton);
	}

	@PostMapping("/deconnexion")
	public ResponseEntity<Void> deconnecter(@CookieValue(name = COOKIE_SESSION, required = false) String jeton) {
		authService.deconnecter(jeton);
		return ResponseEntity.noContent()
			.header(HttpHeaders.SET_COOKIE, construireCookie("", Duration.ZERO))
			.build();
	}

	/** Même réponse que le matricule existe ou non. */
	@PostMapping("/mot-de-passe-oublie")
	public ResponseEntity<Void> demanderMotDePasse(@Valid @RequestBody MotDePasseOublieRequest requete) {
		motDePasseOublieService.demander(requete.matricule());
		return ResponseEntity.noContent().build();
	}

	private String construireCookie(String valeur, Duration duree) {
		return ResponseCookie.from(COOKIE_SESSION, valeur)
			.httpOnly(true)
			.secure(cookieSecurise)
			.sameSite("Strict")
			.path("/api/auth")
			.maxAge(duree)
			.build()
			.toString();
	}

}
