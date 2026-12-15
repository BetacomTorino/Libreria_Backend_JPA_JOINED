package com.betacom.be.exceptions;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Corpo JSON di TUTTE le risposte di errore dell'API.
 * Esempio (409):  { "timestamp": "...", "status": 409, "code": "genre_already_exists",
 *                   "msg": "Esiste gia' un genere con questo nome", "path": "/api/admin/genres" }
 * Esempio (400 di validazione): come sopra, piu' "fieldErrors": [ {field, code, msg}, ... ]
 */
@Getter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ErrorResponse {

	@Builder.Default
	private Instant timestamp = Instant.now();

	private int status;

	private String code;

	private String msg;

	private String path;

	private List<InvalidField> fieldErrors;

	/** Un singolo campo non valido della richiesta (solo per gli errori di validazione). */
	@Getter
	@ToString
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class InvalidField {
		private String field;
		private String code;
		private String msg;
	}
}