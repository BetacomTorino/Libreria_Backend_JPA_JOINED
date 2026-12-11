package com.betacom.be.DTO.input;

import com.betacom.be.enums.OrderStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Cambio di stato di un ordine da parte dell'admin. Validato col gruppo ValidationGroup.Update. */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class OrderStatusReq {

	@NotNull(groups = ValidationGroup.Update.class)
	private OrderStatus status;
}