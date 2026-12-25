package com.example.backend.security;

import com.example.backend.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authentifie la requête à partir de l'en-tête {@code Authorization: Bearer}. Volontairement
 * sans {@code @Component} : Spring Boot l'enregistrerait aussi hors de la chaîne de sécurité.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final String PREFIXE = "Bearer ";

	private final JwtService jwtService;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String entete = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (entete != null && entete.startsWith(PREFIXE)) {
			jwtService.extraireMatricule(entete.substring(PREFIXE.length())).ifPresent(this::authentifier);
		}
		chain.doFilter(request, response);
	}

	private void authentifier(String matricule) {
		SecurityContext contexte = SecurityContextHolder.createEmptyContext();
		contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(matricule, null, List.of()));
		SecurityContextHolder.setContext(contexte);
	}

}
