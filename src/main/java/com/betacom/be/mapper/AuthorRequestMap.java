package com.betacom.be.mapper;

import java.util.List;

import com.betacom.be.DTO.output.AuthorRequestDTO;
import com.betacom.be.models.Author;
import com.betacom.be.models.AuthorRequest;

/**
 * Conversione AuthorRequest -> AuthorRequestDTO.
 * Va chiamato dentro una transazione (nel service) oppure su richieste caricate
 * con i metodi del repository che hanno @EntityGraph: user e claimedAuthor sono LAZY.
 */
public class AuthorRequestMap {

	private AuthorRequestMap() {
	}

	public static AuthorRequestDTO buildAuthorRequestDTO(AuthorRequest r) {
		Author a = r.getClaimedAuthor();
		return AuthorRequestDTO.builder()
				.id(r.getId())
				.userId(r.getUser().getId())
				.username(r.getUser().getUsername())
				.claimedAuthorId(a != null ? a.getId() : null)
				.claimedAuthorName(a != null ? a.getFirstName() + " " + a.getLastName() : null)
				.biography(r.getBiography())
				.status(r.getStatus())
				.rejectionReason(r.getRejectionReason())
				.createdAt(r.getCreatedAt())
				.decidedAt(r.getDecidedAt())
				.build();
	}

	public static List<AuthorRequestDTO> buildAuthorRequestDTOList(List<AuthorRequest> requests) {
		return requests.stream()
				.map(AuthorRequestMap::buildAuthorRequestDTO)
				.toList();
	}
}