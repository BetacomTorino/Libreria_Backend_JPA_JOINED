package com.betacom.be.DTO.input;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Magazzino: nuovo numero di copie di un libro fisico (RF-BOOK-10). */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class BookStockReq {
	@NotNull(groups = ValidationGroup.Update.class, message = "Book_copies_NotNull")
	@PositiveOrZero(groups = ValidationGroup.Update.class, message = "Book_copies_PositiveOrZero")
	private Integer copies;
}