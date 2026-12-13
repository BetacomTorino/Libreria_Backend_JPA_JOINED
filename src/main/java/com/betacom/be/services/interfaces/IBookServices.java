package com.betacom.be.services.interfaces;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import com.betacom.be.DTO.input.BookReq;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;

public interface IBookServices {
	// ---------- creazione e modifica ----------

		/** Admin: nasce APPROVED. Autore: scheda propria aggiunta in automatico, nasce DRAFT/PENDING (RF-BOOK-1, 3, 9). */
		BookDTO create(BookReq req, Long userId);

		/** Admin: modifica immediata. Autore collegato: APPROVED -> PENDING, REJECTED -> PENDING (RF-BOOK-5, 6, 9). */
		BookDTO update(BookReq req, Long userId);

		/** DRAFT o REJECTED -> PENDING; per ebook/audiolibro serve il file caricato (RF-BOOK-3, 5). */
		BookDTO submit(Long bookId, Long userId);

		/** Solo DRAFT/REJECTED senza storico; altrimenti si ritira (RF-BOOK-8, RB-BOOK-7). */
		void delete(Long bookId, Long userId);

		// ---------- file ----------

		/** Copertina opzionale, JPG/PNG (RF-BOOK-1). */
		BookDTO uploadCover(Long bookId, MultipartFile file, Long userId);

		/** PDF per EBOOK, MP3 per AUDIOBOOK, max 100 MB (RF-BOOK-2, RB-FILE-1). */
		BookDTO uploadContent(Long bookId, MultipartFile file, Long userId);

		// ---------- stato e approvazione ----------

		/** APPROVED -> WITHDRAWN, autore collegato o admin (RF-BOOK-7). */
		BookDTO withdraw(Long bookId, Long userId);

		/** Admin: PENDING -> APPROVED (RF-APPR-3). */
		BookDTO approve(Long bookId);

		/** Admin: PENDING -> REJECTED, motivo obbligatorio (RF-APPR-3). */
		BookDTO reject(Long bookId, String reason);

		// ---------- lettura ----------

		/** Dettaglio. userId null = visitatore: i libri non APPROVED li vedono solo autori collegati e admin (RF-CTLG-5, RF-APPR-2). */
		BookDTO getById(Long bookId, Long userId);

		/** Libri dell'autore collegato, con stato e motivo di rifiuto (RF-BOOK-4). */
		Page<BookDTO> listMine(Long userId, Pageable pageable);

		/** Admin: libri PENDING da approvare (RF-APPR-1). */
		Page<BookDTO> listPending(Pageable pageable);

		/** Admin: elenco di gestione con filtri opzionali (null = nessun filtro). */
		Page<BookDTO> listForAdmin(BooksStatus status, BookFormat format, String q, Pageable pageable);

		// ---------- magazzino ----------

		/** Admin: imposta le copie di un libro PHYSICAL, >= 0 (RF-BOOK-10). */
		BookDTO updateStock(Long bookId, int copies);
}
