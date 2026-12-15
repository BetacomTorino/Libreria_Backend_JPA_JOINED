package com.betacom.be.controllers;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.LoginReq;
import com.betacom.be.DTO.input.UserReq;
import com.betacom.be.DTO.input.ValidationGroup;
import com.betacom.be.DTO.output.LoginResult;
import com.betacom.be.services.interfaces.IAuthServices;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final IAuthServices authServices;

	@Value("${jwt.refresh-expiration-days:7}")
	private long refreshExpirationDays;

	@Value("${jwt.cookie-secure:false}")
	private boolean cookieSecure;

	@SecurityRequirements
	@PostMapping("/register")
	public ResponseEntity<Object> register(
			@Validated(ValidationGroup.Create.class) @RequestBody UserReq req) {
		try {
			return ResponseEntity.status(HttpStatus.CREATED).body(authServices.register(req));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@SecurityRequirements
	@PostMapping("/login")
	public ResponseEntity<Object> login(@Valid @RequestBody LoginReq req) {
		try {
			LoginResult result = authServices.login(req);
			return ResponseEntity.ok()
					.header(
							HttpHeaders.SET_COOKIE,
							createRefreshCookie(result.refreshToken(), Duration.ofDays(refreshExpirationDays)).toString()
					)
					.body(result.loginDTO());
		} catch (DisabledException e) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body("user-not-active");
		} catch (BadCredentialsException e) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("login-invalid");
		} catch (AuthenticationException e) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
		}
	}

	@SecurityRequirements
	@PostMapping("/refresh")
	public ResponseEntity<Object> refresh(
			@CookieValue(name = "refresh_token", required = false) String refreshToken) {
		try {
			return ResponseEntity.ok(authServices.refresh(refreshToken));
		} catch (DisabledException e) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
		}
	}

	@SecurityRequirements
	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		return ResponseEntity.noContent()
				.header(
						HttpHeaders.SET_COOKIE,
						createRefreshCookie("", Duration.ZERO).toString()
				)
				.build();
	}

	@GetMapping("/me")
	public ResponseEntity<Object> me(@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		try {
			return ResponseEntity.ok(authServices.me(userId));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	private ResponseCookie createRefreshCookie(String refreshToken, Duration maxAge) {
		return ResponseCookie
				.from("refresh_token", refreshToken)
				.httpOnly(true)
				.secure(cookieSecure)
				.sameSite("Lax")
				.path("/api/auth")
				.maxAge(maxAge)
				.build();
	}
}