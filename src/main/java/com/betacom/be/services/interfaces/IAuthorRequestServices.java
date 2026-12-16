package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.AuthorRequestDecisionReq;
import com.betacom.be.DTO.input.AuthorRequestReq;
import com.betacom.be.DTO.output.AuthorRequestDTO;
import com.betacom.be.enums.RequestStatus;

public interface IAuthorRequestServices {

	// ---------- utente ----------

	/** Invia una richiesta di diventare autore. Una sola PENDING per utente. */
	AuthorRequestDTO create(Long userId, AuthorRequestReq req);

	/** Le richieste dell'utente, dalla più recente. */
	List<AuthorRequestDTO> listMine(Long userId);

	/** Modifica una propria richiesta ancora PENDING. */
	AuthorRequestDTO updateMine(Long userId, AuthorRequestReq req);

	/** Ritira (elimina) una propria richiesta ancora PENDING. */
	void withdrawMine(Long userId, Long id);

	// ---------- admin ----------

	/** Elenco richieste; status null = tutte, altrimenti filtrate (es. PENDING). */
	List<AuthorRequestDTO> listForAdmin(RequestStatus status);

	/** Dettaglio di una richiesta. */
	AuthorRequestDTO getForAdmin(Long id);

	/** Approva o rifiuta una richiesta PENDING. In approvazione collega/crea la scheda autore
	 *  e promuove l'utente a ruolo AUTHOR. */
	AuthorRequestDTO decide(Long id, AuthorRequestDecisionReq req);
}
