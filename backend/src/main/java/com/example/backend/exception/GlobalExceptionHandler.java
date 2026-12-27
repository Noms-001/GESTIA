package com.example.backend.exception;

import com.example.backend.dto.ErreurResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
@Slf4j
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

	@ExceptionHandler(ConflitException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public ErreurResponse gererConflit(ConflitException exception) {
		return new ErreurResponse("CONFLIT", exception.getMessage());
	}

	@ExceptionHandler(DonneesInvalidesException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErreurResponse gererDonneesInvalides(DonneesInvalidesException exception) {
		return new ErreurResponse("DONNEES_INVALIDES", exception.getMessage());
	}

	@ExceptionHandler(RessourceIntrouvableException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ErreurResponse gererRessourceIntrouvable(RessourceIntrouvableException exception) {
		return new ErreurResponse("RESSOURCE_INTROUVABLE", exception.getMessage());
	}

	@ExceptionHandler(EnvoiEmailException.class)
	@ResponseStatus(HttpStatus.BAD_GATEWAY)
	public ErreurResponse gererEnvoiEmail(EnvoiEmailException exception) {
		log.error("Échec de l'envoi d'un email", exception);
		return new ErreurResponse("ENVOI_EMAIL", exception.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErreurResponse gererValidation(MethodArgumentNotValidException exception) {
		FieldError erreur = exception.getBindingResult().getFieldError();
		return new ErreurResponse("DONNEES_INVALIDES",
				erreur != null ? erreur.getDefaultMessage() : "Les données envoyées sont invalides.");
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	@ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
	public ErreurResponse gererTailleFichierDepassee(MaxUploadSizeExceededException exception) {
		return new ErreurResponse("FICHIER_TROP_VOLUMINEUX",
				"Le fichier ou le lot de fichiers dépasse la taille maximale autorisée.");
	}

}
