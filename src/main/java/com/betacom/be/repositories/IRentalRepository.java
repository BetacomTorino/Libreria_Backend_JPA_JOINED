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
}