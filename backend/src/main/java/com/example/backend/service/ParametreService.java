package com.example.backend.service;

import com.example.backend.model.Parametre;
import com.example.backend.repository.ParametreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ParametreService {

	private final ParametreRepository parametreRepository;

	/**
	 * Lit un paramètre entier strictement positif. La valeur par défaut s'applique si le
	 * paramètre est absent, inactif ou invalide.
	 */
	public int lireEntierPositif(String code, int valeurParDefaut) {
		return parametreRepository.findByCodeAndActifTrue(code)
			.map(parametre -> convertir(parametre, valeurParDefaut))
			.orElse(valeurParDefaut);
	}

	private int convertir(Parametre parametre, int valeurParDefaut) {
		try {
			int valeur = Integer.parseInt(parametre.getValeur().trim());
			if (valeur > 0) {
				return valeur;
			}
		}
		catch (NumberFormatException exception) {
			// Traité comme une valeur invalide ci-dessous.
		}
		log.warn("Paramètre {} invalide : valeur par défaut {} appliquée", parametre.getCode(), valeurParDefaut);
		return valeurParDefaut;
	}

}
