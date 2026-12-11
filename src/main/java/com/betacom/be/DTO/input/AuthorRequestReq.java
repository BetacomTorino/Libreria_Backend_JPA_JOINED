package com.betacom.be.DTO.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Richiesta di diventare autore, inviata da un utente.
 * - Create: nuova richiesta (l'utente e' quello loggato, non arriva dal client).
 * - Update: l'utente modifica una propria richiesta ancora PENDING.
 * claimedAuthorId e' facoltativo: l'utente indica una scheda autore gia' esistente
 * che dice essere la sua; se manca, all'approvazione l'admin ne crea una nuova.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthorRequestReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "AuthorRequest_id_NotNull")
	private Long id;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "AuthorRequest_biography_NotBlank")
	private String biography;

	// facoltativo: scheda autore esistente rivendicata dall'utente
	private Long claimedAuthorId;
}