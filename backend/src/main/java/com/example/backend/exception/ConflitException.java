package com.example.backend.exception;

/** L'opération contredit l'état actuel des données (doublon, statut déjà appliqué). */
public class ConflitException extends RuntimeException {

	public ConflitException(String message) {
		super(message);
	}

}
