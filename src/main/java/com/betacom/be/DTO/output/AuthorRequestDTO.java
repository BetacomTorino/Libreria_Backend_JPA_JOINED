package com.betacom.be.DTO.output;

import java.time.Instant;

import com.betacom.be.enums.RequestStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Richiesta autore come la vedono l'utente che l'ha inviata e l'admin. Campi null non inviati. */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthorRequestDTO {
	private Long id;

	private Long userId;
	private String username;

	// scheda autore rivendicata (se indicata)
	private Long claimedAuthorId;
	private String claimedAuthorName;

	private String biography;
	private RequestStatus status;
	private String rejectionReason;
	private Instant createdAt;
	private Instant decidedAt;
}