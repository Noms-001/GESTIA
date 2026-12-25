package com.example.backend.config;

import com.example.backend.security.Espace;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/** Convertit le segment d'URL « pro » ou « admin » en {@link Espace}. */
@Component
public class EspaceConverter implements Converter<String, Espace> {

	@Override
	public Espace convert(String chemin) {
		return Espace.depuisChemin(chemin);
	}

}
