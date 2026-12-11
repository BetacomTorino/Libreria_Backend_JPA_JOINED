package com.betacom.be.DTO.output;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Scheda autore come la vede il client. Usato da solo e dentro BookDTO.authors.
 * Non contiene l'entity User: dell'account si espone al massimo l'id,
 * e solo nella versione per l'admin (vedi AuthorMap.buildAuthorAdminDTO).
 * I campi null non vengono inviati.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthorDTO {
	private Long id;
	private String firstName;
	private String lastName;
	private String biography;
	private String photoPath;

	/** true se la scheda e' collegata a un account (l'autore e' registrato). */
	private Boolean hasAccount;

	/** id dell'account collegato: valorizzato solo per l'admin. */
	private Long userId;
}