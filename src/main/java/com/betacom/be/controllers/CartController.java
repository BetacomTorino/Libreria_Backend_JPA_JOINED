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

import com.betacom.be.DTO.input.CartItemsReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.CartItemDTO;
import com.betacom.be.services.interfaces.ICartServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

	private final ICartServices cartS;

	@GetMapping
	public ResponseEntity<List<CartItemDTO>> myCart(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(cartS.listByUser(userId));
	}

	@PostMapping
	public ResponseEntity<CartItemDTO> addItem(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Create.class) @RequestBody CartItemsReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(cartS.addItem(userId, req));
	}

	@PutMapping
	public ResponseEntity<CartItemDTO> updateQuantity(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Update.class) @RequestBody CartItemsReq req) {
		return ResponseEntity.ok(cartS.updateQuantity(userId, req));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> removeItem(
			@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		cartS.removeItem(userId, id);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping
	public ResponseEntity<Void> clearCart(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		cartS.clearCart(userId);
		return ResponseEntity.noContent().build();
	}
}