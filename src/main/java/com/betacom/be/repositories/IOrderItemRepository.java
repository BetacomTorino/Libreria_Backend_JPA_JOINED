package com.betacom.be.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.models.OrderItem;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;

public interface IOrderItemRepository extends JpaRepository<OrderItem, Long> {

	/**
	 * true se l'utente ha gia' una riga di quel tipo per quel libro in un ordine non annullato.
	 * Serve per V11 (un ebook/audiolibro non si riacquista); puo' essere riusato per V5 (recensioni).
	 */
	boolean existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
			Long userId, Long bookId, ItemType type, OrderStatus excludedStatus);

	/**
	 * Righe di un tipo negli ordini non annullati dell'utente ("La mia libreria").
	 * EntityGraph: carica ordine e libro nella stessa query.
	 */
	@EntityGraph(attributePaths = {"order", "book"})
	List<OrderItem> findByOrderUserIdAndTypeAndOrderStatusNotOrderByIdAsc(
			Long userId, ItemType type, OrderStatus excludedStatus);
}