package com.betacom.be.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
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
import com.betacom.be.DTO.output.OrderDTO;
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
	public ResponseEntity<OrderDTO> checkout(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Validated(ValidationGroup.Create.class) @RequestBody CheckoutReq req) {
		return ResponseEntity.status(HttpStatus.CREATED).body(orderS.checkout(userId, req));
	}

	@GetMapping("/orders")
	public ResponseEntity<List<OrderDTO>> myOrders(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(orderS.listByUser(userId));
	}

	@GetMapping("/orders/{id}")
	public ResponseEntity<OrderDTO> myOrder(
			@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(orderS.getByIdForUser(id, userId));
	}

	@PostMapping("/orders/{id}/cancel")
	public ResponseEntity<OrderDTO> cancel(
			@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(orderS.cancelByUser(id, userId));
	}

	/* ===================== ADMIN ===================== */

	@GetMapping("/admin/orders")
	public ResponseEntity<List<OrderDTO>> allOrders(@RequestParam(required = false) OrderStatus status) {
		return ResponseEntity.ok(orderS.listAll(status));
	}

	@GetMapping("/admin/orders/{id}")
	public ResponseEntity<OrderDTO> order(@PathVariable Long id) {
		return ResponseEntity.ok(orderS.getById(id));
	}

	@PatchMapping("/admin/orders/{id}/status")
	public ResponseEntity<OrderDTO> updateStatus(
			@PathVariable Long id,
			@Validated(ValidationGroup.Update.class) @RequestBody OrderStatusReq req) {
		return ResponseEntity.ok(orderS.updateStatus(id, req.getStatus()));
	}
}