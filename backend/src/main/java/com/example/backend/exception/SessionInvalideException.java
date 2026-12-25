package com.example.backend.exception;

public class SessionInvalideException extends RuntimeException {

	public SessionInvalideException() {
		super("Votre session a expiré. Veuillez vous reconnecter.");
	}

}
