package com.betacom.be.controllers;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.ReviewReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.ReviewDTO;
import com.betacom.be.services.interfaces.IReviewServices;

import org.springframework.web.bind.annotation.RequestBody;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewController {
	private final IReviewServices reviewS;
	
	/* ============ PUBBLICO =============*/
	//recensioni di un libro,le più recenti prima 
	@GetMapping("/books/{bookId}/reviews")
	public ResponseEntity<Page<ReviewDTO>> listByBook(
			@PathVariable Long bookId,
			@PageableDefault(size = 10,sort= "createdAt", direction = Direction.DESC) Pageable pageable){
		return ResponseEntity.ok(reviewS.listByBook(bookId, pageable));
	}
	
	
	/*============= UTENTE =============*/
	@GetMapping("/user/me/reviews")
	public ResponseEntity<List<ReviewDTO>> listMine(
		@AuthenticationPrincipal(expression = "claims['userId']") Long userId){
			return ResponseEntity.ok(reviewS.listMine(userId));
		}
		
	@PostMapping("/books/{bookId}/reviews")
	public ResponseEntity<ReviewDTO> create(
		@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
		@PathVariable Long bookId,
		@Validated(ValidationGroup.Create.class) @RequestBody ReviewReq req){
		return ResponseEntity.status(HttpStatus.CREATED).body(reviewS.create(userId, bookId, req));
			
		}
	@PutMapping("/user/me/reviews")
	public ResponseEntity<ReviewDTO> update(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Update.class) @RequestBody ReviewReq req){
		return ResponseEntity.ok(reviewS.update(userId, req));
	}
	@DeleteMapping("/user/me/reviews/{id}")
	public ResponseEntity<Void> deleteMine(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@PathVariable Long id){
		reviewS.deleteMine(userId, id);
		return ResponseEntity.noContent().build();
 	}
	
	/* ===================== ADMIN ===================== */

	@DeleteMapping("/admin/reviews/{id}")
	public ResponseEntity<Void> deleteAsAdmin(@PathVariable Long id) {
		reviewS.deleteAsAdmin(id);
		return ResponseEntity.noContent().build();
	}
	
}
