package com.betacom.be.mapper;

import java.math.BigDecimal;
import java.util.List;

import com.betacom.be.DTO.output.OrderDTO;
import com.betacom.be.DTO.output.OrderItemDTO;
import com.betacom.be.models.Address;
import com.betacom.be.models.Order;
import com.betacom.be.models.OrderItem;

/**
 * Conversione entita' -> DTO.
 * Va chiamato dentro una transazione (nel service): user, items e book sono LAZY.
 */
public class OrderMap {

	private OrderMap() {
	}

	public static OrderDTO toDTO(Order o) {
		Address a = o.getShippingAddress();
		return OrderDTO.builder()
				.id(o.getId())
				.userId(o.getUser().getId())
				.username(o.getUser().getUsername())
				.createdAt(o.getCreatedAt())
				.totalAmount(o.getTotalAmount())
				.cardLast4(o.getCardLast4())
				.deliveryMethod(o.getDeliveryMethod())
				.shippingStreet(a == null ? null : a.getStreet())
				.shippingCity(a == null ? null : a.getCity())
				.shippingZipCode(a == null ? null : a.getZipCode())
				.shippingProvince(a == null ? null : a.getProvince())
				.status(o.getStatus())
				.shippedAt(o.getShippedAt())
				.deliveredAt(o.getDeliveredAt())
				.pickedUpAt(o.getPickedUpAt())
				.items(o.getItems().stream().map(OrderMap::toDTO).toList())
				.build();
	}

	public static OrderItemDTO toDTO(OrderItem i) {
		return OrderItemDTO.builder()
				.id(i.getId())
				.bookId(i.getBook().getId())
				.bookTitle(i.getBook().getTitle())
				.bookFormat(i.getBook().getFormat())
				.type(i.getType())
				.quantity(i.getQuantity())
				.unitPrice(i.getUnitPrice())
				.subtotal(i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
				.build();
	}

	public static List<OrderDTO> toDTOList(List<Order> orders) {
		return orders.stream().map(OrderMap::toDTO).toList();
	}
}