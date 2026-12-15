package com.betacom.be.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.GenreReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.GenreDTO;
import com.betacom.be.services.interfaces.IGenreServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GenreController {

	private final IGenreServices genreS;

	/* ===================== PUBBLICO ===================== */

	@GetMapping("/genres")
	public ResponseEntity<List<GenreDTO>> list() {
		return ResponseEntity.ok(genreS.list());
	}

	@GetMapping("/genres/{id}")
	public ResponseEntity<GenreDTO> getById(@PathVariable Long id) {
		return ResponseEntity.ok(genreS.getById(id));
	}

	/* ===================== ADMIN ===================== */

	@PostMapping("/admin/genres")
	public ResponseEntity<GenreDTO> create(@Validated(ValidationGroup.Create.class) @RequestBody GenreReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(genreS.create(req));
	}

	@PutMapping("/admin/genres")
	public ResponseEntity<GenreDTO> update(@Validated(ValidationGroup.Update.class) @RequestBody GenreReq req) {
		return ResponseEntity.ok(genreS.update(req));
	}

	@DeleteMapping("/admin/genres/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		genreS.delete(id);
		return ResponseEntity.noContent().build();
	}
}
