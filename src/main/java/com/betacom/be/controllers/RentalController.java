package com.betacom.be.controllers;

import java.util.List;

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

import com.betacom.be.DTO.input.RentalDueDateReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.RentalDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.services.interfaces.IRentalServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RentalController {

	private final IRentalServices rentalS;

	@GetMapping("/rentals")
	public ResponseEntity<List<RentalDTO>> myRentals(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(rentalS.listByUser(userId));
	}

	@GetMapping("/rentals/{id}")
	public ResponseEntity<RentalDTO> myRental(
			@PathVariable Long id,
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(rentalS.getByIdForUser(id, userId));
	}

	@GetMapping("/admin/rentals")
	public ResponseEntity<List<RentalDTO>> allRentals(
			@RequestParam(required = false) RentalStatus status,
			@RequestParam(required = false) BookFormat format) {
		return ResponseEntity.ok(rentalS.list(status, format));
	}

	@GetMapping("/admin/rentals/{id}")
	public ResponseEntity<RentalDTO> rental(@PathVariable Long id) {
		return ResponseEntity.ok(rentalS.getById(id));
	}

	@PostMapping("/admin/rentals/{id}/pickup")
	public ResponseEntity<RentalDTO> pickUp(@PathVariable Long id) {
		rentalS.pickUp(id);
		return ResponseEntity.ok(rentalS.getById(id));
	}

	@PostMapping("/admin/rentals/{id}/return")
	public ResponseEntity<RentalDTO> returnRental(@PathVariable Long id) {
		rentalS.returnRental(id);
		return ResponseEntity.ok(rentalS.getById(id));
	}

	@PostMapping("/admin/rentals/{id}/penalty/pay")
	public ResponseEntity<RentalDTO> payPenalty(@PathVariable Long id) {
		rentalS.payPenalty(id);
		return ResponseEntity.ok(rentalS.getById(id));
	}

	@PostMapping("/admin/rentals/{id}/terminate")
	public ResponseEntity<RentalDTO> terminate(@PathVariable Long id) {
		rentalS.terminate(id);
		return ResponseEntity.ok(rentalS.getById(id));
	}

	@PatchMapping("/admin/rentals/{id}/due-date")
	public ResponseEntity<RentalDTO> updateDueAt(
			@PathVariable Long id,
			@Validated(ValidationGroup.Update.class) @RequestBody RentalDueDateReq req) {
		rentalS.updateDueAt(id, req.getDueAt());
		return ResponseEntity.ok(rentalS.getById(id));
	}
}
