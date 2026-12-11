package com.betacom.be.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.enums.OrderStatus;
import com.betacom.be.models.Order;

public interface IOrderRepository extends JpaRepository<Order, Long> {

	/** Storico ordini di un utente, dal piu' recente. */
	List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

	/** Ordini per stato (es. PAID = da spedire), dal piu' vecchio: per l'admin. */
	List<Order> findByStatusOrderByCreatedAtAsc(OrderStatus status);

	List<Order> findAllByOrderByCreatedAtDesc();
}