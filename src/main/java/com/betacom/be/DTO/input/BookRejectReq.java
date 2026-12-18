package com.betacom.be.DTO.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Rifiuto di un libro da parte dell'admin: il motivo e' obbligatorio (RF-APPR-3). */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class BookRejectReq {
	@NotBlank(groups = ValidationGroup.Update.class, message = "Book_rejectionReason_NotBlank")
	@Size(groups = ValidationGroup.Update.class, max = 1000, message = "Book_rejectionReason_Size")
	private String reason;
}