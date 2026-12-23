package com.betacom.be.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.models.OrderItem;
import java.util.List;
import java.math.BigDecimal;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;

import com.betacom.be.DTO.output.TopBookDTO;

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

				/** Incasso degli acquisti (RF-STAT-1), esclusi gli ordini annullati. COALESCE: 0 se non ce ne sono. */
	@Query("""
			SELECT COALESCE(SUM(oi.unitPrice * oi.quantity), 0)
			FROM OrderItem oi
			WHERE oi.type = com.betacom.be.enums.ItemType.PURCHASE
			  AND oi.order.status <> com.betacom.be.enums.OrderStatus.CANCELLED
			""")
	BigDecimal sumPurchaseRevenue();

	/** Libri piu' venduti (RF-STAT-2): si contano le copie, non gli ordini. */
	@Query("""
			SELECT new com.betacom.be.DTO.output.TopBookDTO(b.id, b.title, b.format, b.coverPath, SUM(oi.quantity))
			FROM OrderItem oi JOIN oi.book b
			WHERE oi.type = com.betacom.be.enums.ItemType.PURCHASE
			  AND oi.order.status <> com.betacom.be.enums.OrderStatus.CANCELLED
			GROUP BY b.id, b.title, b.format, b.coverPath
			ORDER BY SUM(oi.quantity) DESC, b.title, b.id
			""")
	List<TopBookDTO> findTopSold(Limit limit);
}