package com.example.backend.controller;

import com.example.backend.dto.ConnexionRequest;
import com.example.backend.dto.ConnexionResponse;
import com.example.backend.dto.MotDePasseOublieRequest;
import com.example.backend.security.Espace;
import com.example.backend.service.AuthService;
import com.example.backend.service.MotDePasseOublieService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

@RestController
@RequestMapping("/api/{espace:pro|admin}/auth")
public class AuthController {

	private static final String COOKIE_PREFIXE = "gestia_session_";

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
	public ResponseEntity<ConnexionResponse> connecter(@PathVariable Espace espace,
			@Valid @RequestBody ConnexionRequest requete) {
		AuthService.Session session = authService.connecter(requete, espace);
		return ResponseEntity.ok()
			.header(HttpHeaders.SET_COOKIE, construireCookie(espace, session.jetonRenouvellement(), dureeSession))
			.body(session.reponse());
	}

	@PostMapping("/rafraichir")
	public ConnexionResponse rafraichir(@PathVariable Espace espace, HttpServletRequest requete) {
		return authService.rafraichir(lireJeton(espace, requete), espace);
	}

	@PostMapping("/deconnexion")
	public ResponseEntity<Void> deconnecter(@PathVariable Espace espace, HttpServletRequest requete) {
		authService.deconnecter(lireJeton(espace, requete), espace);
		return ResponseEntity.noContent()
			.header(HttpHeaders.SET_COOKIE, construireCookie(espace, "", Duration.ZERO))
			.build();
	}

	/** Même réponse que le matricule existe ou non. */
	@PostMapping("/mot-de-passe-oublie")
	public ResponseEntity<Void> demanderMotDePasse(@PathVariable Espace espace,
			@Valid @RequestBody MotDePasseOublieRequest requete) {
		motDePasseOublieService.demander(requete.matricule(), espace);
		return ResponseEntity.noContent().build();
	}

	/** Chaque espace a son cookie : les deux sessions sont indépendantes. */
	private String lireJeton(Espace espace, HttpServletRequest requete) {
		Cookie cookie = WebUtils.getCookie(requete, COOKIE_PREFIXE + espace.chemin());
		return cookie != null ? cookie.getValue() : null;
	}

	private String construireCookie(Espace espace, String valeur, Duration duree) {
		return ResponseCookie.from(COOKIE_PREFIXE + espace.chemin(), valeur)
			.httpOnly(true)
			.secure(cookieSecurise)
			.sameSite("Strict")
			.path("/api/" + espace.chemin() + "/auth")
			.maxAge(duree)
			.build()
			.toString();
	}

}
