package com.betacom.be.repositories;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.models.Rental;

public interface IRentalRepository extends JpaRepository<Rental, Long> {
	@EntityGraph(attributePaths = {"user", "book"})
	List<Rental> findByUserIdOrderByIdDesc(Long userId);

	@EntityGraph(attributePaths = {"user", "book"})
	@Query("""
			SELECT r FROM Rental r
			WHERE (:status IS NULL OR r.status = :status)
			  AND (:format IS NULL OR r.book.format = :format)
			ORDER BY r.id DESC
			""")
	List<Rental> search(@Param("status") RentalStatus status, @Param("format") BookFormat format);

	boolean existsByOrderItemId(Long orderItemId);

	Optional<Rental> findByPreviousRentalId(Long previousRentalId);

	boolean existsByUserIdAndBookIdAndStatusIn(Long userId, Long bookId, Collection<RentalStatus> statuses);

	@EntityGraph(attributePaths = {"book"})
	List<Rental> findByStatusAndDueAtBefore(RentalStatus status, Instant now);

	@EntityGraph(attributePaths = {"book"})
	@Query("""
			SELECT r FROM Rental r
			WHERE r.status = :status
			  AND r.orderItem.order.createdAt < :limit
			""")
	List<Rental> findByStatusAndPaidBefore(@Param("status") RentalStatus status, @Param("limit") Instant limit);
}
