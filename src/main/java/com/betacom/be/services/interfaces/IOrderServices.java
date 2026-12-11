package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.CheckoutReq;
import com.betacom.be.DTO.output.OrderDTO;
import com.betacom.be.enums.OrderStatus;

public interface IOrderServices {

	/** Crea un ordine dal carrello dell'utente e svuota il carrello. */
	OrderDTO checkout(Long userId, CheckoutReq req) throws Exception;

	/** Storico ordini dell'utente. */
	List<OrderDTO> listByUser(Long userId) throws Exception;

	/** Dettaglio di un ordine, solo se appartiene all'utente. */
	OrderDTO getByIdForUser(Long orderId, Long userId) throws Exception;

	/** L'utente annulla un proprio ordine ancora in stato PAID. */
	OrderDTO cancelByUser(Long orderId, Long userId) throws Exception;

	/** Admin: tutti gli ordini, o solo quelli di uno stato se status != null. */
	List<OrderDTO> listAll(OrderStatus status);

	/** Admin: dettaglio di qualunque ordine. */
	OrderDTO getById(Long orderId) throws Exception;

	/** Admin: avanza lo stato dell'ordine rispettando le transizioni ammesse. */
	OrderDTO updateStatus(Long orderId, OrderStatus newStatus) throws Exception;
}