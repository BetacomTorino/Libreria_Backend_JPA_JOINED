package com.betacom.be.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.RentalDueDateReq;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.services.interfaces.IRentalServices;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RentalController {

	private final IRentalServices rentalS;

	@GetMapping("/rentals")
	public ResponseEntity<Object> myRentals(@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(rentalS.listByUser(userId));
	}

	@GetMapping("/rentals/{id}")
	public ResponseEntity<Object> myRental(
			@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		try {
			return ResponseEntity.ok(rentalS.getByIdForUser(id, userId));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/admin/rentals")
	public ResponseEntity<Object> allRentals(
			@RequestParam(required = false) RentalStatus status,
			@RequestParam(required = false) BookFormat format) {
		return ResponseEntity.ok(rentalS.list(status, format));
	}

	@GetMapping("/admin/rentals/{id}")
	public ResponseEntity<Object> rental(@PathVariable Long id) {
		try {
			return ResponseEntity.ok(rentalS.getById(id));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PostMapping("/admin/rentals/{id}/pickup")
	public ResponseEntity<Object> pickUp(@PathVariable Long id) {
		try {
			rentalS.pickUp(id);
			return ResponseEntity.ok(rentalS.getById(id));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PostMapping("/admin/rentals/{id}/return")
	public ResponseEntity<Object> returnRental(@PathVariable Long id) {
		try {
			rentalS.returnRental(id);
			return ResponseEntity.ok(rentalS.getById(id));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PostMapping("/admin/rentals/{id}/penalty/pay")
	public ResponseEntity<Object> payPenalty(@PathVariable Long id) {
		try {
			rentalS.payPenalty(id);
			return ResponseEntity.ok(rentalS.getById(id));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PostMapping("/admin/rentals/{id}/terminate")
	public ResponseEntity<Object> terminate(@PathVariable Long id) {
		try {
			rentalS.terminate(id);
			return ResponseEntity.ok(rentalS.getById(id));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PatchMapping("/admin/rentals/{id}/due-date")
	public ResponseEntity<Object> updateDueAt(
			@PathVariable Long id,
			@Valid @RequestBody RentalDueDateReq req) {
		try {
			rentalS.updateDueAt(id, req.getDueAt());
			return ResponseEntity.ok(rentalS.getById(id));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}
}
