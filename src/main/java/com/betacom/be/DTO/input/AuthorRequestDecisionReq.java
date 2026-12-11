package com.betacom.be.DTO.input;

import com.betacom.be.enums.RequestStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Decisione dell'admin su una richiesta autore: APPROVED oppure REJECTED.
 * Il motivo e' obbligatorio solo se la richiesta viene rifiutata
 * (stessa regola del CHECK chk_author_requests_rejection_reason).
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthorRequestDecisionReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "AuthorRequest_status_NotNull")
	private RequestStatus status;

	private String rejectionReason;

	// JsonIgnore: non e' un campo del JSON, solo una regola di validazione
	@JsonIgnore
	@AssertTrue(groups = ValidationGroup.Update.class, message = "AuthorRequest_decision_Invalid")
	public boolean isDecisionConsistent() {
		if (status == null) {
			return true; // gia' segnalato da @NotNull
		}
		return switch (status) {
			case APPROVED -> rejectionReason == null || rejectionReason.isBlank();
			case REJECTED -> rejectionReason != null && !rejectionReason.isBlank();
			case PENDING -> false; // l'admin decide: non si torna a PENDING
		};
	}
}