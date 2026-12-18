package com.betacom.be.services.interfaces;

import org.springframework.data.domain.Page;

import com.betacom.be.DTO.input.CatalogFilterReq;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.CatalogSort;

/** Catalogo pubblico: solo letture. */
public interface ICatalogServices {

	/** Elenco dei libri APPROVED con ricerca, filtri, ordinamento e paginazione (RF-CTLG-1..4). */
	Page<BookDTO> search(CatalogFilterReq filter);

	/**
	 * Dettaglio di un libro.
	 * userId null = visitatore non loggato; admin = true se il token ha ruolo ADMIN.
	 */
	BookDTO getDetail(Long bookId, Long userId, boolean admin);

	/**
	 * Libri APPROVED di un autore, per la sua pagina pubblica (RF-APROF-5).
	 * I dati della scheda autore si leggono con GET /api/authors/{id}.
	 */
	Page<BookDTO> getAuthorBooks(Long authorId, CatalogSort sort, Integer page, Integer size);
}