package com.betacom.be.mapper;

import java.math.BigDecimal;
import java.util.List;

import com.betacom.be.DTO.output.CartItemDTO;
import com.betacom.be.enums.ItemType;
import com.betacom.be.models.Book;
import com.betacom.be.models.CartItem;

/**
 * Conversione CartItem -> CartItemDTO.
 * Va chiamato dentro una transazione (nel service): book e renewalOfRental sono LAZY.
 * Il prezzo e' quello ATTUALE del libro: viene congelato solo nell'ordine (OrderItem.unitPrice).
 */
public final class CartItemMap {

	private CartItemMap() {
	}

	public static CartItemDTO buildCartItemDTO(CartItem c) {
		Book b = c.getBook();
		BigDecimal unitPrice = (c.getType() == ItemType.RENTAL) ? b.getRentalPrice() : b.getPurchasePrice();
		return CartItemDTO.builder()
				.id(c.getId())
				.bookId(b.getId())
				.bookTitle(b.getTitle())
				.coverPath(b.getCoverPath())
				.bookFormat(b.getFormat())
				.type(c.getType())
				.quantity(c.getQuantity())
				.unitPrice(unitPrice)
				.subtotal(unitPrice.multiply(BigDecimal.valueOf(c.getQuantity())))
				.renewalOfRentalId(c.getRenewalOfRental() == null ? null : c.getRenewalOfRental().getId())
				.createdAt(c.getCreatedAt())
				.build();
	}

	public static List<CartItemDTO> buildCartItemDTOList(List<CartItem> items) {
		return items.stream()
				.map(CartItemMap::buildCartItemDTO)
				.toList();
	}
}