package com.betacom.be.repositories;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.models.Rental;
import java.math.BigDecimal;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;

import com.betacom.be.DTO.output.TopBookDTO;

public interface IRentalRepository extends JpaRepository<Rental, Long> {

	@EntityGraph(attributePaths = {"user", "book"})
	List<Rental> findByUserIdOrderByIdDesc(Long userId);

	@EntityGraph(attributePaths = {"user", "book"})
	Optional<Rental> findByIdAndUserId(Long id, Long userId);

	@EntityGraph(attributePaths = {"user", "book"})
	List<Rental> findAllByOrderByIdDesc();

	@EntityGraph(attributePaths = {"user", "book"})
	List<Rental> findByStatusOrderByIdDesc(RentalStatus status);

	@EntityGraph(attributePaths = {"user", "book"})
	List<Rental> findByBookFormatOrderByIdDesc(BookFormat format);

	@EntityGraph(attributePaths = {"user", "book"})
	List<Rental> findByStatusAndBookFormatOrderByIdDesc(RentalStatus status, BookFormat format);

	boolean existsByOrderItemId(Long orderItemId);

	Optional<Rental> findByOrderItemId(Long orderItemId);

	Optional<Rental> findByPreviousRentalId(Long previousRentalId);

	boolean existsByUserIdAndBookIdAndStatusIn(Long userId, Long bookId, Collection<RentalStatus> statuses);

	@EntityGraph(attributePaths = "book")
	List<Rental> findByStatusAndDueAtBefore(RentalStatus status, Instant limit);

	@EntityGraph(attributePaths = "book")
	List<Rental> findByStatusAndOrderItemOrderCreatedAtBefore(RentalStatus status, Instant limit);

	/** Noleggi dell'utente in certi stati ("La mia libreria"). */
	@EntityGraph(attributePaths = "book")
	List<Rental> findByUserIdAndStatusInOrderByIdAsc(Long userId, Collection<RentalStatus> statuses);

	long countByStatus(RentalStatus status);

	/**
	 * Incasso dei noleggi (RF-STAT-1). Non si contano quelli rimborsati:
	 * gli ordini annullati e le prenotazioni non ritirate (RF-RENT-5).
	 * Un rinnovo annullato (previousRental valorizzato) invece si conta: non e' rimborsato (RB-RENT-4).
	 */
	@Query("""
			SELECT COALESCE(SUM(r.orderItem.unitPrice), 0)
			FROM Rental r
			WHERE r.orderItem.order.status <> com.betacom.be.enums.OrderStatus.CANCELLED
			  AND (r.status <> com.betacom.be.enums.RentalStatus.CANCELLED OR r.previousRental IS NOT NULL)
			""")
	BigDecimal sumRentalRevenue();

	/** Penali incassate: solo quelle gia' pagate. */
	@Query("SELECT COALESCE(SUM(r.penaltyAmount), 0) FROM Rental r WHERE r.penaltyPaidAt IS NOT NULL")
	BigDecimal sumPaidPenalties();

	/** Libri piu' noleggiati (RF-STAT-2), con lo stesso filtro dell'incasso. */
	@Query("""
			SELECT new com.betacom.be.DTO.output.TopBookDTO(b.id, b.title, b.format, b.coverPath, COUNT(r))
			FROM Rental r JOIN r.book b
			WHERE r.orderItem.order.status <> com.betacom.be.enums.OrderStatus.CANCELLED
			  AND (r.status <> com.betacom.be.enums.RentalStatus.CANCELLED OR r.previousRental IS NOT NULL)
			GROUP BY b.id, b.title, b.format, b.coverPath
			ORDER BY COUNT(r) DESC, b.title, b.id
			""")
	List<TopBookDTO> findTopRented(Limit limit);
}