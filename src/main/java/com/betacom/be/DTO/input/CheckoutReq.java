package com.betacom.be.DTO.input;

import com.betacom.be.enums.DeliveryMethod;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Dati del checkout. Le righe dell'ordine arrivano dal carrello dell'utente.
 * Il numero di carta non viene salvato: si tengono solo le ultime 4 cifre.
 * Validato col gruppo ValidationGroup.Create (vedi OrderController).
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class CheckoutReq {

	@NotBlank(groups = ValidationGroup.Create.class)
	@Pattern(regexp = "\\d{13,19}", message = "numero di carta non valido", groups = ValidationGroup.Create.class)
	@ToString.Exclude
	private String cardNumber;

	/** Obbligatorio solo se ci sono acquisti di libri fisici (V9). */
	private DeliveryMethod deliveryMethod;

	/* Indirizzo di spedizione: se manca si usa quello del profilo utente. */
	private String shippingStreet;
	private String shippingCity;

	@Pattern(regexp = "\\d{5}", message = "CAP non valido", groups = ValidationGroup.Create.class)
	private String shippingZipCode;

	@Pattern(regexp = "[A-Za-z]{2}", message = "provincia non valida", groups = ValidationGroup.Create.class)
	private String shippingProvince;
}