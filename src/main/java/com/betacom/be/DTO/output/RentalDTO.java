package com.betacom.be.DTO.output;

import java.math.BigDecimal;
import java.time.Instant;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.RentalStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RentalDTO {
	private Long id;
	private Long orderItemId;

	private Long userId;
	private String username;

	private Long bookId;
	private String bookTitle;
	private BookFormat bookFormat;

	private Long previousRentalId;

	private RentalStatus status;

	private Instant pickedUpAt;
	private Instant startAt;
	private Instant dueAt;
	private Instant returnedAt;

	private BigDecimal penaltyAmount;
	private Instant penaltyPaidAt;
}
