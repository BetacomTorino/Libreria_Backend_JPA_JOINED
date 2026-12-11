package com.betacom.be.mapper;

import java.util.List;

import com.betacom.be.DTO.output.AuthorDTO;
import com.betacom.be.models.Author;

/**
 * Conversione Author -> AuthorDTO.
 * Va chiamato dentro una transazione (nel service): user e' LAZY.
 */
public class AuthorMap {

	private AuthorMap() {
	}

	/** Versione pubblica: catalogo, dettaglio libro, pagina autore. */
	public static AuthorDTO buildAuthorDTO(Author a) {
		return AuthorDTO.builder()
				.id(a.getId())
				.firstName(a.getFirstName())
				.lastName(a.getLastName())
				.biography(a.getBiography())
				.photoPath(a.getPhotoPath())
				.hasAccount(a.getUser() != null)
				.build();
	}

	/** Versione admin: in piu' l'id dell'account collegato. */
	public static AuthorDTO buildAuthorAdminDTO(Author a) {
		AuthorDTO dto = buildAuthorDTO(a);
		dto.setUserId(a.getUser() != null ? a.getUser().getId() : null);
		return dto;
	}

	public static List<AuthorDTO> buildAuthorDTOList(List<Author> authors) {
		return authors.stream()
				.map(AuthorMap::buildAuthorDTO)
				.toList();
	}

	public static List<AuthorDTO> buildAuthorAdminDTOList(List<Author> authors) {
		return authors.stream()
				.map(AuthorMap::buildAuthorAdminDTO)
				.toList();
	}
}