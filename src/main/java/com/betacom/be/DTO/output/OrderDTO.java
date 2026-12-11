package com.betacom.be.DTO.output;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.betacom.be.enums.DeliveryMethod;
import com.betacom.be.enums.OrderStatus;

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
public class OrderDTO {

	private Long id;
	private Long userId;
	private String username;
	private Instant createdAt;
	private BigDecimal totalAmount;
	private String cardLast4;
	private DeliveryMethod deliveryMethod;
	private String shippingStreet;
	private String shippingCity;
	private String shippingZipCode;
	private String shippingProvince;
	private OrderStatus status;
	private Instant shippedAt;
	private Instant deliveredAt;
	private Instant pickedUpAt;
	private List<OrderItemDTO> items;
}