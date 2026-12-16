package com.betacom.be.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.UserPasswordReq;
import com.betacom.be.DTO.input.UserProfileReq;
import com.betacom.be.DTO.input.UserRoleReq;
import com.betacom.be.DTO.input.UserStatusReq;
import com.betacom.be.DTO.output.UserDTO;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.services.interfaces.IUserServices;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

	private final IUserServices userS;

	/* ===================== UTENTE ===================== */

	@GetMapping("/users/me")
	public ResponseEntity<UserDTO> myProfile(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(userS.getProfile(userId));
	}

	@PutMapping("/users/me")
	public ResponseEntity<UserDTO> updateMyProfile(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Valid @RequestBody UserProfileReq req) {
		return ResponseEntity.ok(userS.updateProfile(userId, req));
	}

	@PatchMapping("/users/me/password")
	public ResponseEntity<Void> changeMyPassword(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId,
			@Valid @RequestBody UserPasswordReq req) {
		userS.changePassword(userId, req);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/users/me")
	public ResponseEntity<Void> deactivateMyAccount(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		userS.deactivateOwnAccount(userId);
		return ResponseEntity.noContent().build();
	}

	/* ===================== ADMIN ===================== */

	@GetMapping("/admin/users")
	public ResponseEntity<List<UserDTO>> listUsers(
			@RequestParam(required = false) UserRole role,
			@RequestParam(required = false) UserStatus status) {
		return ResponseEntity.ok(userS.listAll(role, status));
	}

	@GetMapping("/admin/users/{id}")
	public ResponseEntity<UserDTO> getUser(@PathVariable Long id) {
		return ResponseEntity.ok(userS.getById(id));
	}

	@PatchMapping("/admin/users/{id}/status")
	public ResponseEntity<UserDTO> updateUserStatus(
			@PathVariable Long id,
			@Valid @RequestBody UserStatusReq req,
			@AuthenticationPrincipal(expression = "claims['userId']") Long adminId) {
		return ResponseEntity.ok(userS.updateStatus(id, req.getStatus(), adminId));
	}

	@PatchMapping("/admin/users/{id}/role")
	public ResponseEntity<UserDTO> updateUserRole(
			@PathVariable Long id,
			@Valid @RequestBody UserRoleReq req,
			@AuthenticationPrincipal(expression = "claims['userId']") Long adminId) {
		return ResponseEntity.ok(userS.updateRole(id, req.getRole(), adminId));
	}
}