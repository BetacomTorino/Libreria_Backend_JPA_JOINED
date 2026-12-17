package com.betacom.be.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.ReviewMessageReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.ReviewMessageDTO;
import com.betacom.be.services.interfaces.IReviewMessageServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewMessageController {

	private final IReviewMessageServices messageS;

	/* ===================== PUBBLICO ===================== */

	// conversazione sotto una recensione, in ordine cronologico
	@GetMapping("/reviews/{reviewId}/messages")
	public ResponseEntity<List<ReviewMessageDTO>> listByReview(@PathVariable Long reviewId) {
		return ResponseEntity.ok(messageS.listByReview(reviewId));
	}

	/* ===================== RECENSORE / AUTORE ===================== */

	@PostMapping("/reviews/{reviewId}/messages")
	public ResponseEntity<ReviewMessageDTO> create(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@PathVariable Long reviewId,
			@Validated(ValidationGroup.Create.class) @RequestBody ReviewMessageReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(messageS.create(userId, reviewId, req));
	}

	@PutMapping("/users/me/review-messages")
	public ResponseEntity<ReviewMessageDTO> update(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Update.class) @RequestBody ReviewMessageReq req) {
		return ResponseEntity.ok(messageS.update(userId, req));
	}

	/* ===================== ADMIN ===================== */

	@DeleteMapping("/admin/review-messages/{id}")
	public ResponseEntity<Void> deleteAsAdmin(@PathVariable Long id) {
		messageS.deleteAsAdmin(id);
		return ResponseEntity.noContent().build();
	}
}