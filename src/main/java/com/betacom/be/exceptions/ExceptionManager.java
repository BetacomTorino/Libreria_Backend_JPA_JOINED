package com.betacom.be.exceptions;

import java.util.Comparator;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Gestore centralizzato degli errori: intercetta le eccezioni uscite dai controller
 * e le trasforma in una risposta ErrorResponse con lo status HTTP giusto.
 */
@Slf4j
@RequiredArgsConstructor
@RestControllerAdvice
public class ExceptionManager {

	private final ISystemMessageServices msgServices;

	// ---------- errori nostri ----------

	/** Errori previsti, lanciati dai nostri service: status e codice li decide chi lancia. */
	@ExceptionHandler(LibreriaException.class)
	public ResponseEntity<ErrorResponse> handleLibreria(LibreriaException e, HttpServletRequest request) {
		log.debug("{} {} -> {} {}", request.getMethod(), request.getRequestURI(), e.getStatus().value(), e.getCode());
		return build(e.getStatus(), e.getCode(), request, null);
	}

	/** Body non valido (@Validated): restituisce TUTTI i campi sbagliati, non solo il primo. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
		List<ErrorResponse.InvalidField> fields = e.getBindingResult().getFieldErrors().stream()
				.sorted(Comparator.comparing(FieldError::getField))
				.map(fe -> invalidField(fe.getField(),
						fe.isBindingFailure() ? "request_param_invalid" : fe.getDefaultMessage()))
				.toList();
		return build(HttpStatus.BAD_REQUEST, "validation_failed", request, fields);
	}

	// ---------- richieste sbagliate dal client (4xx) ----------

	/** JSON rotto, tipo sbagliato nel body ("quantity":"abc"), valore di enum inesistente, body mancante. */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleBodyNotReadable(HttpMessageNotReadableException e, HttpServletRequest request) {
		log.debug("Body non leggibile su {} {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
		return build(HttpStatus.BAD_REQUEST, "request_body_invalid", request, null);
	}

	/** Parametro dell'URL del tipo sbagliato: /orders/abc quando serve un Long, ?status=XYZ per un enum. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "request_param_invalid", request,
				List.of(invalidField(e.getName(), "request_param_invalid")));
	}

	/** Parametro obbligatorio assente: ?userId= mancante. */
	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException e, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "request_param_missing", request,
				List.of(invalidField(e.getParameterName(), "request_param_missing")));
	}

	/** Upload senza il campo del file (es. "file" mancante nel form multipart). */
	@ExceptionHandler(MissingServletRequestPartException.class)
	public ResponseEntity<ErrorResponse> handleMissingPart(MissingServletRequestPartException e, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "request_param_missing", request,
				List.of(invalidField(e.getRequestPartName(), "request_param_missing")));
	}

	/** File oltre spring.servlet.multipart.max-file-size (100 MB). */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ErrorResponse> handleMaxUpload(MaxUploadSizeExceededException e, HttpServletRequest request) {
		return build(HttpStatus.PAYLOAD_TOO_LARGE, "file_too_large", request, null);
	}

	/** Content-Type sbagliato, es. JSON su un endpoint che vuole multipart/form-data. */
	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMediaType(HttpMediaTypeNotSupportedException e, HttpServletRequest request) {
		return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "media_type_not_supported", request, null);
	}

	/** URL che non esiste. */
	@ExceptionHandler({ NoResourceFoundException.class, NoHandlerFoundException.class })
	public ResponseEntity<ErrorResponse> handleNotFound(Exception e, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, "resource_not_found", request, null);
	}

	/** URL giusto ma metodo HTTP sbagliato: DELETE dove esiste solo GET. */
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
		return build(HttpStatus.METHOD_NOT_ALLOWED, "method_not_allowed", request, null);
	}

	// ---------- sicurezza (lanciate dentro controller e service) ----------

	/** Login con username o password sbagliati. */
	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException e, HttpServletRequest request) {
		return build(HttpStatus.UNAUTHORIZED, "login_invalid", request, null);
	}

	/** Login di un utente non attivo (DISABLED o DELETED). */
	@ExceptionHandler(DisabledException.class)
	public ResponseEntity<ErrorResponse> handleDisabled(DisabledException e, HttpServletRequest request) {
		return build(HttpStatus.FORBIDDEN, "user_not_active", request, null);
	}

	/** Ogni altro problema di autenticazione: non sappiamo chi sei. */
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException e, HttpServletRequest request) {
		log.debug("Autenticazione fallita su {} {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
		return build(HttpStatus.UNAUTHORIZED, "unauthorized", request, null);
	}

	/** @PreAuthorize non soddisfatto: sappiamo chi sei, ma non hai il ruolo giusto. */
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException e, HttpServletRequest request) {
		return build(HttpStatus.FORBIDDEN, "access_denied", request, null);
	}

	// ---------- reti di sicurezza ----------

	/** Il DB rifiuta la scrittura (vincolo unique o foreign key) perche' il service non ha controllato prima. */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException e, HttpServletRequest request) {
		log.warn("Vincolo del DB violato su {} {}: {}", request.getMethod(), request.getRequestURI(),
				e.getMostSpecificCause().getMessage());
		return build(HttpStatus.CONFLICT, "data_conflict", request, null);
	}

	/** Tutto il resto: se Spring lo classifica come errore del client lo rispettiamo, altrimenti e' un bug. */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception e, HttpServletRequest request) {
		if (e instanceof org.springframework.web.ErrorResponse springError
				&& springError.getStatusCode().is4xxClientError()) {
			log.debug("Richiesta non valida su {} {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
			return build(HttpStatus.valueOf(springError.getStatusCode().value()), "request_invalid", request, null);
		}
		log.error("Errore non previsto su {} {}", request.getMethod(), request.getRequestURI(), e);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", request, null);
	}

	// ---------- metodi di supporto ----------

	private ErrorResponse.InvalidField invalidField(String field, String code) {
		return ErrorResponse.InvalidField.builder()
				.field(field)
				.code(code)
				.msg(msgServices.get(code))
				.build();
	}

	private ResponseEntity<ErrorResponse> build(HttpStatus status, String code, HttpServletRequest request,
			List<ErrorResponse.InvalidField> fieldErrors) {
		ErrorResponse body = ErrorResponse.builder()
				.status(status.value())
				.code(code)
				.msg(msgServices.get(code))
				.path(request.getRequestURI())
				.fieldErrors(fieldErrors)
				.build();
		return ResponseEntity.status(status).body(body);
	}
}