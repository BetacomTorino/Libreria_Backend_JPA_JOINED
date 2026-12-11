package com.betacom.be.DTO.output;

import java.math.BigDecimal;
import java.time.Instant;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.ItemType;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CartItemDTO {
	private Long id;
	private Long bookId;
	private String bookTitle;
	private String coverPath;
	private BookFormat bookFormat;
	private ItemType type;
	private Integer quantity;
	private BigDecimal unitPrice;
	private BigDecimal subtotal;
	private Long renewalOfRentalId;
	private Instant createdAt;
}
