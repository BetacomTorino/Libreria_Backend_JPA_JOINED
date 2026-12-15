package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.CartItemsReq;
import com.betacom.be.DTO.output.CartItemDTO;

public interface ICartServices {

	List<CartItemDTO> listByUser(Long userId);

	CartItemDTO addItem(Long userId, CartItemsReq req);

	CartItemDTO updateQuantity(Long userId, CartItemsReq req);

	void removeItem(Long userId, Long cartItemId);

	void clearCart(Long userId);
}