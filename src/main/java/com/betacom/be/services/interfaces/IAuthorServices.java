package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.AuthorReq;
import com.betacom.be.DTO.output.AuthorDTO;

public interface IAuthorServices {

	// ---------- pubblico ----------

	/** Elenco autori in ordine alfabetico (cognome, nome). */
	List<AuthorDTO> list();

	/** Ricerca per nome o cognome; q null/vuoto = tutti. */
	List<AuthorDTO> search(String q);

	/** Dettaglio scheda autore. */
	AuthorDTO getById(Long id);

	// ---------- autore collegato ----------

	/** Scheda dell'autore collegato all'account loggato. */
	AuthorDTO getMine(Long userId);

	// ---------- admin ----------

	/** Elenco per l'admin (con l'id dell'account collegato). */
	List<AuthorDTO> listForAdmin();

	/** Crea una scheda autore (senza account collegato: il legame nasce dall'approvazione di una richiesta). */
	AuthorDTO create(AuthorReq req);

	/** Modifica nome/cognome/biografia di una scheda. */
	AuthorDTO update(AuthorReq req);

	/** Elimina una scheda autore senza libri collegati (book_authors è RESTRICT). */
	void delete(Long id);
}
