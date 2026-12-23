package com.betacom.be.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.output.LibraryItemDTO;
import com.betacom.be.services.interfaces.ILibraryServices;

import lombok.RequiredArgsConstructor;

/** "La mia libreria" (RF-LIB-1). Il file del libro si apre con GET /api/files/{bookId}. */
@RestController
@RequestMapping("/api/library")
@RequiredArgsConstructor
public class LibraryController {

	private final ILibraryServices libraryS;

	/** L'utente si legge dal token: ognuno vede solo la propria libreria. */
	@GetMapping
	public ResponseEntity<List<LibraryItemDTO>> myLibrary(
			@AuthenticationPrincipal(expression = "claims['userId']") Long userId) {
		return ResponseEntity.ok(libraryS.listByUser(userId));
	}
}
