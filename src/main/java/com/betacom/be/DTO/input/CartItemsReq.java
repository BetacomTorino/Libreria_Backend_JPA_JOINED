package com.betacom.be.DTO.input;

import com.betacom.be.enums.ItemType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Create: aggiunta di un libro al carrello (bookId, type, quantity; renewalOfRentalId solo per i rinnovi).
 * Update: cambio della quantita' di una riga (id, quantity).
 * L'utente NON arriva dal client: e' sempre l'utente loggato.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItemsReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "CartItem_id_NotNull")
	private Long id;

	@NotNull(groups = ValidationGroup.Create.class, message = "CartItem_bookId_NotNull")
	private Long bookId;

	@NotNull(groups = ValidationGroup.Create.class, message = "CartItem_type_NotNull")
	private ItemType type;

	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "CartItem_quantity_NotNull")
	@Min(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, value = 1, message = "CartItem_quantity_Min")
	private Integer quantity;

	// facoltativo: valorizzato solo quando si mette nel carrello il rinnovo di un noleggio
	private Long renewalOfRentalId;
}