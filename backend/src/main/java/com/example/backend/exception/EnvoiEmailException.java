package com.example.backend.exception;

/** L'email n'a pas pu être envoyé : l'opération qui en dépend est annulée. */
public class EnvoiEmailException extends RuntimeException {

	public EnvoiEmailException(String message, Throwable cause) {
		super(message, cause);
	}

}
