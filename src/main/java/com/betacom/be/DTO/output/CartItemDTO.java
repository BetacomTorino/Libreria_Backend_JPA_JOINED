package com.betacom.be.DTO.output;

import java.time.OffsetDateTime;

import com.betacom.be.enums.ItemType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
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
public class CartItemDTO {
	private long id;
	private long bookId;
	private String bookTitle;
	private ItemType type;
	private Integer quantity;
	private long renewalOfRendalId;
	private OffsetDateTime createdAt;
	

}
