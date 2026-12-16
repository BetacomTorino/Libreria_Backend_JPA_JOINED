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

import com.betacom.be.DTO.input.CategoryReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.CategoryDTO;
import com.betacom.be.services.interfaces.ICategoryServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CategoryController {

	private final ICategoryServices categoryS;

	/* ===================== PUBBLICO ===================== */

	@GetMapping("/categories")
	public ResponseEntity<List<CategoryDTO>> list() {
		return ResponseEntity.ok(categoryS.list());
	}

	@GetMapping("/categories/{id}")
	public ResponseEntity<CategoryDTO> getById(@PathVariable Long id) {
		return ResponseEntity.ok(categoryS.getById(id));
	}

	/* ===================== ADMIN ===================== */

	@PostMapping("/admin/categories")
	public ResponseEntity<CategoryDTO> create(@Validated(ValidationGroup.Create.class) @RequestBody CategoryReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(categoryS.create(req));
	}

	@PutMapping("/admin/categories")
	public ResponseEntity<CategoryDTO> update(@Validated(ValidationGroup.Update.class) @RequestBody CategoryReq req) {
		return ResponseEntity.ok(categoryS.update(req));
	}

	@DeleteMapping("/admin/categories/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		categoryS.delete(id);
		return ResponseEntity.noContent().build();
	}
}