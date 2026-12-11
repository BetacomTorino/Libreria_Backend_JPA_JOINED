package com.betacom.be.DTO.output;

import java.math.BigDecimal;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.ItemType;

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
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemDTO {

	private Long id;
	private Long bookId;
	private String bookTitle;
	private BookFormat bookFormat;
	private ItemType type;
	private Integer quantity;
	private BigDecimal unitPrice;
	/** unitPrice * quantity */
	private BigDecimal subtotal;
}