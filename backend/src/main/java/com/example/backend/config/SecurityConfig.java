package com.example.backend.config;

import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.Espace;
import com.example.backend.security.JwtAuthenticationFilter;
import com.example.backend.service.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
			UtilisateurRepository utilisateurRepository) throws Exception {
		return http
			// API sans session serveur ; le cookie de renouvellement est protégé par SameSite=Strict.
			.csrf(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.logout(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(requetes -> requetes.requestMatchers("/api/pro/auth/**", "/api/admin/auth/**", "/error")
				.permitAll()
				.requestMatchers("/api/pro/**")
				.hasAuthority(Espace.PRO.autorite())
				.requestMatchers("/api/admin/**")
				.hasAuthority(Espace.ADMIN.autorite())
				// Toute API doit appartenir à un espace.
				.anyRequest()
				.denyAll())
			.exceptionHandling(
					erreurs -> erreurs.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
			.addFilterBefore(new JwtAuthenticationFilter(jwtService, utilisateurRepository),
					UsernamePasswordAuthenticationFilter.class)
			.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

}
