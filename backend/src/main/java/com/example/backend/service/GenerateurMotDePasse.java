package com.example.backend.service;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class GenerateurMotDePasse {

	private static final int LONGUEUR = 12;

	/** Sans les caractères faciles à confondre (0/O, 1/l/I). */
	private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

	private final SecureRandom generateur = new SecureRandom();

	public String generer() {
		StringBuilder motDePasse = new StringBuilder(LONGUEUR);
		for (int i = 0; i < LONGUEUR; i++) {
			motDePasse.append(CARACTERES.charAt(generateur.nextInt(CARACTERES.length())));
		}
		return motDePasse.toString();
	}

}
