package com.betacom.be.exceptions;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

/**
 * Errori della security che nascono nei FILTRI, prima dei controller
 * (quindi l'ExceptionManager non li vede): scrive lo stesso JSON ErrorResponse.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final ISystemMessageServices msgServices;
	private final ObjectMapper objectMapper;

	/** 401: token assente, non valido o scaduto. */
	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException e) throws IOException {
		log.debug("401 su {} {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
		write(request, response, HttpStatus.UNAUTHORIZED, "unauthorized");
	}

	/** 403: token valido, ma il ruolo non basta per questo URL. */
	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException e) throws IOException {
		log.debug("403 su {} {}", request.getMethod(), request.getRequestURI());
		write(request, response, HttpStatus.FORBIDDEN, "access_denied");
	}

	private void write(HttpServletRequest request, HttpServletResponse response,
			HttpStatus status, String code) throws IOException {
		ErrorResponse body = ErrorResponse.builder()
				.status(status.value())
				.code(code)
				.msg(msgServices.get(code))
				.path(request.getRequestURI())
				.build();

		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		objectMapper.writeValue(response.getOutputStream(), body);
	}
}
