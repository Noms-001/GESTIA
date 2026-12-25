package com.example.backend.exception;

public class IdentifiantsInvalidesException extends RuntimeException {

	public IdentifiantsInvalidesException() {
		super("Matricule ou mot de passe incorrect.");
	}

}
