package com.betacom.be.services.interfaces;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.betacom.be.DTO.input.ReviewMessageReq;
import com.betacom.be.DTO.input.ReviewReq;
import com.betacom.be.DTO.output.ReviewDTO;
import com.betacom.be.DTO.output.ReviewMessageDTO;

/*
 * BOZZA. La gestione delle eccezioni e' ancora generica (throws Exception):
 * quando il collega mergia le eccezioni custom, sostituire i new Exception(...).
 */
public interface IReviewServices {

	// ---------- recensioni ----------

	/** Crea una recensione per un libro. Una sola per utente/libro (UNIQUE).
	 *  TODO V5: solo dopo acquisto/noleggio. TODO V6: l'autore non recensisce i propri libri. */
	ReviewDTO create(Long bookId, Long userId, ReviewReq req) throws Exception;

	/** Modifica la propria recensione (req.id). */
	ReviewDTO update(Long userId, ReviewReq req) throws Exception;

	/** Elimina la propria recensione (i messaggi collegati cadono in cascata). */
	void delete(Long reviewId, Long userId) throws Exception;

	/** Recensioni di un libro, paginate (dettaglio libro). */
	Page<ReviewDTO> listByBook(Long bookId, Pageable pageable) throws Exception;

	/** Media dei voti di un libro; null se non ci sono recensioni. */
	Double averageRating(Long bookId) throws Exception;

	// ---------- conversazione (recensione <-> autore) ----------

	/** Aggiunge un messaggio alla conversazione. V7: niente due messaggi di fila dallo stesso mittente.
	 *  TODO V7: il primo messaggio deve essere dell'autore; mittente = recensore o autore del libro. */
	ReviewMessageDTO addMessage(Long reviewId, Long senderId, ReviewMessageReq req) throws Exception;

	/** Messaggi della conversazione in ordine cronologico. */
	List<ReviewMessageDTO> listMessages(Long reviewId) throws Exception;
}
