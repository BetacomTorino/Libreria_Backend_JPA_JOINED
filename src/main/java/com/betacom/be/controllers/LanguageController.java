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

import com.betacom.be.DTO.input.LanguageReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.LanguageDTO;
import com.betacom.be.services.interfaces.ILanguageServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class LanguageController {

	private final ILanguageServices languageS;

	/* ===================== PUBBLICO ===================== */

	@GetMapping("/languages")
	public ResponseEntity<List<LanguageDTO>> list() {
		return ResponseEntity.ok(languageS.list());
	}

	@GetMapping("/languages/{id}")
	public ResponseEntity<LanguageDTO> getById(@PathVariable Long id) {
		return ResponseEntity.ok(languageS.getById(id));
	}

	/* ===================== ADMIN ===================== */

	@PostMapping("/admin/languages")
	public ResponseEntity<LanguageDTO> create(@Validated(ValidationGroup.Create.class) @RequestBody LanguageReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(languageS.create(req));
	}

	@PutMapping("/admin/languages")
	public ResponseEntity<LanguageDTO> update(@Validated(ValidationGroup.Update.class) @RequestBody LanguageReq req) {
		return ResponseEntity.ok(languageS.update(req));
	}

	@DeleteMapping("/admin/languages/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		languageS.delete(id);
		return ResponseEntity.noContent().build();
	}
}