package com.betacom.be.controllers;

import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.ReviewMessageReq;
import com.betacom.be.DTO.input.ReviewReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.services.interfaces.IReviewServices;

import lombok.RequiredArgsConstructor;

/*
 * BOZZA. TODO (area sicurezza): con il login, userId/senderId vanno presi dall'utente
 * autenticato e non dal parametro. TODO (eccezioni): il try/catch generico va allineato
 * all'handler del collega appena mergiato.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewController {

	private final IReviewServices reviewS;

	/* ===================== RECENSIONI ===================== */

	@PostMapping("/books/{bookId}/reviews")
	public ResponseEntity<Object> create(@PathVariable Long bookId, @RequestParam Long userId,
			@Validated(ValidationGroup.Create.class) @RequestBody ReviewReq req) {
		try {
			return ResponseEntity.ok(reviewS.create(bookId, userId, req));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PutMapping("/reviews")
	public ResponseEntity<Object> update(@RequestParam Long userId,
			@Validated(ValidationGroup.Update.class) @RequestBody ReviewReq req) {
		try {
			return ResponseEntity.ok(reviewS.update(userId, req));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@DeleteMapping("/reviews/{id}")
	public ResponseEntity<Object> delete(@PathVariable Long id, @RequestParam Long userId) {
		try {
			reviewS.delete(id, userId);
			return ResponseEntity.noContent().build();
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/books/{bookId}/reviews")
	public ResponseEntity<Object> listByBook(@PathVariable Long bookId, Pageable pageable) {
		try {
			return ResponseEntity.ok(reviewS.listByBook(bookId, pageable));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/books/{bookId}/reviews/average")
	public ResponseEntity<Object> averageRating(@PathVariable Long bookId) {
		try {
			return ResponseEntity.ok(reviewS.averageRating(bookId));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	/* ===================== CONVERSAZIONE ===================== */

	@PostMapping("/reviews/{reviewId}/messages")
	public ResponseEntity<Object> addMessage(@PathVariable Long reviewId, @RequestParam Long senderId,
			@Validated(ValidationGroup.Create.class) @RequestBody ReviewMessageReq req) {
		try {
			return ResponseEntity.ok(reviewS.addMessage(reviewId, senderId, req));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/reviews/{reviewId}/messages")
	public ResponseEntity<Object> listMessages(@PathVariable Long reviewId) {
		try {
			return ResponseEntity.ok(reviewS.listMessages(reviewId));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}
}
