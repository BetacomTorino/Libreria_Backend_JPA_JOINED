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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.AuthorReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.AuthorDTO;
import com.betacom.be.services.interfaces.IAuthorServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthorController {

	private final IAuthorServices authorS;

	/* ===================== PUBBLICO ===================== */

	@GetMapping("/authors")
	public ResponseEntity<List<AuthorDTO>> list() {
		return ResponseEntity.ok(authorS.list());
	}

	@GetMapping("/authors/search")
	public ResponseEntity<List<AuthorDTO>> search(@RequestParam(required = false) String q) {
		return ResponseEntity.ok(authorS.search(q));
	}

	@GetMapping("/authors/{id}")
	public ResponseEntity<AuthorDTO> getById(@PathVariable Long id) {
		return ResponseEntity.ok(authorS.getById(id));
	}

	/* ===================== AUTORE COLLEGATO ===================== */

	@GetMapping("/author/me")
	public ResponseEntity<AuthorDTO> getMine(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(authorS.getMine(userId));
	}

	/* ===================== ADMIN ===================== */

	@GetMapping("/admin/authors")
	public ResponseEntity<List<AuthorDTO>> listForAdmin() {
		return ResponseEntity.ok(authorS.listForAdmin());
	}

	@PostMapping("/admin/authors")
	public ResponseEntity<AuthorDTO> create(@Validated(ValidationGroup.Create.class) @RequestBody AuthorReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authorS.create(req));
	}

	@PutMapping("/admin/authors")
	public ResponseEntity<AuthorDTO> update(@Validated(ValidationGroup.Update.class) @RequestBody AuthorReq req) {
		return ResponseEntity.ok(authorS.update(req));
	}

	@DeleteMapping("/admin/authors/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		authorS.delete(id);
		return ResponseEntity.noContent().build();
	}
}
