package com.betacom.be.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.CheckoutReq;
import com.betacom.be.DTO.input.OrderStatusReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.services.interfaces.IOrderServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrderController {

	private final IOrderServices orderS;

	/* ===================== UTENTE ===================== */

	@PostMapping("/orders/checkout")
	public ResponseEntity<Object> checkout(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Create.class) @RequestBody CheckoutReq req) {
		try {
			return ResponseEntity.ok(orderS.checkout(userId, req));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/orders")
	public ResponseEntity<Object> myOrders(@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		try {
			return ResponseEntity.ok(orderS.listByUser(userId));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/orders/{id}")
	public ResponseEntity<Object> myOrder(
			@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		try {
			return ResponseEntity.ok(orderS.getByIdForUser(id, userId));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PostMapping("/orders/{id}/cancel")
	public ResponseEntity<Object> cancel(
			@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		try {
			return ResponseEntity.ok(orderS.cancelByUser(id, userId));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	/* ===================== ADMIN ===================== */

	@GetMapping("/admin/orders")
	public ResponseEntity<Object> allOrders(@RequestParam(required = false) OrderStatus status) {
		return ResponseEntity.ok(orderS.listAll(status));
	}

	@GetMapping("/admin/orders/{id}")
	public ResponseEntity<Object> order(@PathVariable Long id) {
		try {
			return ResponseEntity.ok(orderS.getById(id));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PatchMapping("/admin/orders/{id}/status")
	public ResponseEntity<Object> updateStatus(@PathVariable Long id, @Validated(ValidationGroup.Update.class) @RequestBody OrderStatusReq req) {
		try {
			return ResponseEntity.ok(orderS.updateStatus(id, req.getStatus()));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}
}