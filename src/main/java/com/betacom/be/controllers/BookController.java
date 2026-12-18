package com.betacom.be.controllers;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.betacom.be.DTO.input.BookRejectReq;
import com.betacom.be.DTO.input.BookReq;
import com.betacom.be.DTO.input.BookStockReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.services.interfaces.IBookServices;

import lombok.RequiredArgsConstructor;

/**
 * Gestione libri.
 * /api/author/** -> ruolo AUTHOR o ADMIN; /api/admin/** -> solo ADMIN (SecurityConfig).
 * Il dettaglio di un libro e' GET /api/books/{id} (CatalogController).
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookController {

	private final IBookServices bookS;

	/* ===================== AUTORE E ADMIN ===================== */

	/**
	 * Creazione (RF-BOOK-1). Stesso metodo su due indirizzi: Angular usa quello
	 * della sua area. Il service legge il ruolo e decide lo stato iniziale
	 * (admin -> APPROVED, autore -> DRAFT).
	 */
	@PostMapping({ "/author/books", "/admin/books" })
	public ResponseEntity<BookDTO> create(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Create.class) @RequestBody BookReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(bookS.create(req, userId));
	}

	/** Modifica (RF-BOOK-5, 6, 9): l'id del libro e' nel body. */
	@PutMapping({ "/author/books", "/admin/books" })
	public ResponseEntity<BookDTO> update(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Update.class) @RequestBody BookReq req) {
		return ResponseEntity.ok(bookS.update(req, userId));
	}

	/** Ritiro dal catalogo (RF-BOOK-7): autore collegato o admin. */
	@PostMapping({ "/author/books/{id}/withdraw", "/admin/books/{id}/withdraw" })
	public ResponseEntity<BookDTO> withdraw(@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(bookS.withdraw(id, userId));
	}

	/** Eliminazione di una bozza o di un libro rifiutato senza storico (RF-BOOK-8). */
	@DeleteMapping({ "/author/books/{id}", "/admin/books/{id}" })
	public ResponseEntity<Void> delete(@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		bookS.delete(id, userId);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Copertina JPG/PNG, massimo 5 MB (RF-BOOK-1).
	 * Il client manda un form multipart con un campo "file"; Swagger mostra il pulsante per scegliere il file.
	 */
	@PostMapping(value = { "/author/books/{id}/cover", "/admin/books/{id}/cover" },
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<BookDTO> uploadCover(@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@RequestParam("file") MultipartFile file) {
		return ResponseEntity.ok(bookS.uploadCover(id, file, userId));
	}

	/** File del libro: PDF per EBOOK, MP3 per AUDIOBOOK, massimo 100 MB (RF-BOOK-2). */
	@PostMapping(value = { "/author/books/{id}/file", "/admin/books/{id}/file" },
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<BookDTO> uploadContent(@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@RequestParam("file") MultipartFile file) {
		return ResponseEntity.ok(bookS.uploadContent(id, file, userId));
	}

	/* ===================== AUTORE ===================== */

	/** Invio in approvazione: DRAFT o REJECTED -> PENDING (RF-BOOK-3, 5). */
	@PostMapping("/author/books/{id}/submit")
	public ResponseEntity<BookDTO> submit(@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(bookS.submit(id, userId));
	}

	/**
	 * I miei libri, in tutti gli stati (RF-BOOK-4).
	 * Qui il login e' obbligatorio, quindi l'expression claims['userId'] e' sicura.
	 */
	@GetMapping("/author/books")
	public ResponseEntity<Page<BookDTO>> listMine(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size) {
		return ResponseEntity.ok(bookS.listMine(userId, page, size));
	}

	/* ===================== ADMIN ===================== */

	/** Approvazione: PENDING -> APPROVED, il libro entra in catalogo (RF-APPR-3). */
	@PostMapping("/admin/books/{id}/approve")
	public ResponseEntity<BookDTO> approve(@PathVariable Long id) {
		return ResponseEntity.ok(bookS.approve(id));
	}

	/** Rifiuto con motivo obbligatorio: PENDING -> REJECTED (RF-APPR-3). */
	@PostMapping("/admin/books/{id}/reject")
	public ResponseEntity<BookDTO> reject(@PathVariable Long id,
			@Validated(ValidationGroup.Update.class) @RequestBody BookRejectReq req) {
		return ResponseEntity.ok(bookS.reject(id, req.getReason()));
	}

	/** Magazzino: imposta le copie di un libro fisico (RF-BOOK-10). */
	@PatchMapping("/admin/books/{id}/stock")
	public ResponseEntity<BookDTO> updateStock(@PathVariable Long id,
			@Validated(ValidationGroup.Update.class) @RequestBody BookStockReq req) {
		return ResponseEntity.ok(bookS.updateStock(id, req.getCopies()));
	}

	/** Libri da approvare, dal piu' vecchio (RF-APPR-1). */
	@GetMapping("/admin/books/pending")
	public ResponseEntity<Page<BookDTO>> listPending(
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size) {
		return ResponseEntity.ok(bookS.listPending(page, size));
	}

	/** Elenco di gestione: GET /api/admin/books?status=REJECTED&format=EBOOK&q=eco */
	@GetMapping("/admin/books")
	public ResponseEntity<Page<BookDTO>> listForAdmin(
			@RequestParam(required = false) BooksStatus status,
			@RequestParam(required = false) BookFormat format,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size) {
		return ResponseEntity.ok(bookS.listForAdmin(status, format, q, page, size));
	}
}