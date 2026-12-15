package com.betacom.be.DTO.input;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
public class RentalDueDateReq {
	@NotNull(groups = ValidationGroup.Update.class, message = "Rental_dueAt_NotNull")
	private Instant dueAt;
}
