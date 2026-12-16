package com.betacom.be.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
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

import com.betacom.be.DTO.input.AuthorRequestDecisionReq;
import com.betacom.be.DTO.input.AuthorRequestReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.AuthorRequestDTO;
import com.betacom.be.enums.RequestStatus;
import com.betacom.be.services.interfaces.IAuthorRequestServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthorRequestController {

	private final IAuthorRequestServices requestS;

	/* ===================== UTENTE ===================== */

	@PostMapping("/author-requests")
	public ResponseEntity<AuthorRequestDTO> create(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Create.class) @RequestBody AuthorRequestReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(requestS.create(userId, req));
	}

	@GetMapping("/author-requests")
	public ResponseEntity<List<AuthorRequestDTO>> listMine(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(requestS.listMine(userId));
	}

	@PutMapping("/author-requests")
	public ResponseEntity<AuthorRequestDTO> updateMine(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Update.class) @RequestBody AuthorRequestReq req) {
		return ResponseEntity.ok(requestS.updateMine(userId, req));
	}

	@DeleteMapping("/author-requests/{id}")
	public ResponseEntity<Void> withdrawMine(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@PathVariable Long id) {
		requestS.withdrawMine(userId, id);
		return ResponseEntity.noContent().build();
	}

	/* ===================== ADMIN ===================== */

	@GetMapping("/admin/author-requests")
	public ResponseEntity<List<AuthorRequestDTO>> listForAdmin(
			@RequestParam(required = false) RequestStatus status) {
		return ResponseEntity.ok(requestS.listForAdmin(status));
	}

	@GetMapping("/admin/author-requests/{id}")
	public ResponseEntity<AuthorRequestDTO> getForAdmin(@PathVariable Long id) {
		return ResponseEntity.ok(requestS.getForAdmin(id));
	}

	@PatchMapping("/admin/author-requests/{id}/decision")
	public ResponseEntity<AuthorRequestDTO> decide(@PathVariable Long id,
			@Validated(ValidationGroup.Update.class) @RequestBody AuthorRequestDecisionReq req) {
		return ResponseEntity.ok(requestS.decide(id, req));
	}
}
