package com.example.backend.exception;

import com.example.backend.dto.ErreurResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(IdentifiantsInvalidesException.class)
	@ResponseStatus(HttpStatus.UNAUTHORIZED)
	public ErreurResponse gererIdentifiantsInvalides(IdentifiantsInvalidesException exception) {
		return new ErreurResponse("IDENTIFIANTS_INVALIDES", exception.getMessage());
	}

	@ExceptionHandler(SessionInvalideException.class)
	@ResponseStatus(HttpStatus.UNAUTHORIZED)
	public ErreurResponse gererSessionInvalide(SessionInvalideException exception) {
		return new ErreurResponse("SESSION_INVALIDE", exception.getMessage());
	}

	@ExceptionHandler(CompteBloqueException.class)
	public ResponseEntity<ErreurResponse> gererCompteBloque(CompteBloqueException exception) {
		return ResponseEntity.status(HttpStatus.LOCKED)
			.header(HttpHeaders.RETRY_AFTER, String.valueOf(exception.getSecondesRestantes()))
			.body(new ErreurResponse("COMPTE_BLOQUE", exception.getMessage()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErreurResponse gererValidation(MethodArgumentNotValidException exception) {
		FieldError erreur = exception.getBindingResult().getFieldError();
		return new ErreurResponse("DONNEES_INVALIDES",
				erreur != null ? erreur.getDefaultMessage() : "Les données envoyées sont invalides.");
	}

}
