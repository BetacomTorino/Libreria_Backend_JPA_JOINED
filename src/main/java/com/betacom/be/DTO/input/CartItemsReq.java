package com.betacom.be.DTO.input;

import com.betacom.be.enums.ItemType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class CartItemsReq {
	@NotNull(message = "cart-no-id", groups = ValidationGroup.Update.class)
	private long id;
	
	@NotNull(message = "cart-no-user", groups = ValidationGroup.Create.class)
	private long userId;
	
	@NotNull(message = "cart-no-user", groups = ValidationGroup.Create.class)
	private long bookId;
	
	@NotNull(message = "cart-no-type", groups = ValidationGroup.Create.class )
	private ItemType type;
	
	@NotNull(message = "cart-no-quantity", groups = ValidationGroup.class)
	@Min(value = 1, message = "cart-quantity-min",
	      groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private Integer quantity;
	
	//per il rinnovo del noleggio
	private long renewalOfRentalId;
	

}
