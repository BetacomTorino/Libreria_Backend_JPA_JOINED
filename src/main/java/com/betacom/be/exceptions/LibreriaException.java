package com.betacom.be.exceptions;

import org.springframework.http.HttpStatus;

import lombok.Getter;

/**
 * Eccezione applicativa di Libreria.
 * - code: chiave della tabella dei messaggi (es. "genre_not_found"); il testo per l'utente
 *   lo cerca l'ExceptionManager.
 * - status: codice HTTP della risposta (400 se non indicato).
 */
@Getter
public class LibreriaException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final HttpStatus status;

	public LibreriaException(String code) {
		this(code, HttpStatus.BAD_REQUEST);
	}

	public LibreriaException(String code, HttpStatus status) {
		super(code);
		this.status = status;
	}

	public String getCode() {
		return getMessage();
	}

	/** 404: la risorsa non esiste (o non e' tua). */
	public static LibreriaException notFound(String code) {
		return new LibreriaException(code, HttpStatus.NOT_FOUND);
	}

	/** 409: la richiesta e' valida ma viola una regola (gia' esiste, copie finite...). */
	public static LibreriaException conflict(String code) {
		return new LibreriaException(code, HttpStatus.CONFLICT);
	}

	/** 403: sei autenticato ma non puoi farlo (es. non sei autore del libro). */
	public static LibreriaException forbidden(String code) {
		return new LibreriaException(code, HttpStatus.FORBIDDEN);
	}
}