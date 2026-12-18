package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.betacom.be.exceptions.ErrorResponse;
import com.betacom.be.exceptions.ExceptionManager;
import com.betacom.be.exceptions.ISystemMessageServices;
import com.betacom.be.exceptions.LibreriaException;

import jakarta.servlet.http.HttpServletRequest;

/** Unit test di ExceptionManager: ogni handler mappa l'eccezione sullo status/codice giusto. */
class ExceptionManagerTest {

	private ISystemMessageServices msg;
	private ExceptionManager manager;
	private HttpServletRequest request;

	@BeforeEach
	void setUp() {
		msg = mock(ISystemMessageServices.class);
		when(msg.get(anyString())).thenReturn("messaggio");
		manager = new ExceptionManager(msg);
		request = mock(HttpServletRequest.class);
		when(request.getMethod()).thenReturn("GET");
		when(request.getRequestURI()).thenReturn("/api/test");
	}

	private void assertResponse(ResponseEntity<ErrorResponse> resp, HttpStatus status, String code) {
		assertEquals(status.value(), resp.getStatusCode().value());
		assertEquals(code, resp.getBody().getCode());
	}

	@Test
	void libreria_usesStatusAndCodeFromException() {
		assertResponse(manager.handleLibreria(LibreriaException.notFound("genre_not_found"), request),
				HttpStatus.NOT_FOUND, "genre_not_found");
		assertResponse(manager.handleLibreria(LibreriaException.conflict("already"), request),
				HttpStatus.CONFLICT, "already");
	}

	@Test
	void validation_collectsFieldErrors() {
		FieldError fe = new FieldError("obj", "titolo", "non puo' essere vuoto");
		BindingResult br = mock(BindingResult.class);
		when(br.getFieldErrors()).thenReturn(List.of(fe));
		MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
		when(ex.getBindingResult()).thenReturn(br);

		ResponseEntity<ErrorResponse> resp = manager.handleValidation(ex, request);
		assertResponse(resp, HttpStatus.BAD_REQUEST, "validation_failed");
		assertEquals("titolo", resp.getBody().getFieldErrors().get(0).getField());
	}

	@Test
	void bodyNotReadable_badRequest() {
		HttpMessageNotReadableException ex = mock(HttpMessageNotReadableException.class);
		when(ex.getMessage()).thenReturn("json rotto");
		assertResponse(manager.handleBodyNotReadable(ex, request), HttpStatus.BAD_REQUEST, "request_body_invalid");
	}

	@Test
	void typeMismatch_badRequest() {
		MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
		when(ex.getName()).thenReturn("id");
		assertResponse(manager.handleTypeMismatch(ex, request), HttpStatus.BAD_REQUEST, "request_param_invalid");
	}

	@Test
	void missingParam_badRequest() {
		MissingServletRequestParameterException ex = new MissingServletRequestParameterException("userId", "Long");
		assertResponse(manager.handleMissingParam(ex, request), HttpStatus.BAD_REQUEST, "request_param_missing");
	}

	@Test
	void notFound_resourceNotFound() {
		assertResponse(manager.handleNotFound(new RuntimeException("x"), request),
				HttpStatus.NOT_FOUND, "resource_not_found");
	}

	@Test
	void methodNotAllowed() throws Exception {
		HttpRequestMethodNotSupportedException ex = new HttpRequestMethodNotSupportedException("DELETE");
		assertResponse(manager.handleMethodNotAllowed(ex, request), HttpStatus.METHOD_NOT_ALLOWED, "method_not_allowed");
	}

	@Test
	void badCredentials_unauthorized() {
		assertResponse(manager.handleBadCredentials(new BadCredentialsException("x"), request),
				HttpStatus.UNAUTHORIZED, "login_invalid");
	}

	@Test
	void disabled_forbidden() {
		assertResponse(manager.handleDisabled(new DisabledException("x"), request),
				HttpStatus.FORBIDDEN, "user_not_active");
	}

	@Test
	void authentication_unauthorized() {
		AuthenticationException ex = new AuthenticationException("x") {
			private static final long serialVersionUID = 1L;
		};
		assertResponse(manager.handleAuthentication(ex, request), HttpStatus.UNAUTHORIZED, "unauthorized");
	}

	@Test
	void accessDenied_forbidden() {
		assertResponse(manager.handleAccessDenied(new AccessDeniedException("x"), request),
				HttpStatus.FORBIDDEN, "access_denied");
	}

	@Test
	void dataIntegrity_conflict() {
		assertResponse(manager.handleDataIntegrity(new DataIntegrityViolationException("vincolo"), request),
				HttpStatus.CONFLICT, "data_conflict");
	}

	@Test
	void unexpected_internalError() {
		assertResponse(manager.handleUnexpected(new Exception("boom"), request),
				HttpStatus.INTERNAL_SERVER_ERROR, "internal_error");
	}
}
