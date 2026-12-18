package com.betacom.be.repositories;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.models.Review;

public interface IReviewRepository extends JpaRepository<Review, Long> {
	@EntityGraph(attributePaths = "user")
	Page<Review> findByBookId(Long bookId, Pageable pageable);

	boolean existsByUserIdAndBookId(Long userId, Long bookId);

	Optional<Review> findByIdAndUserId(Long id, Long userId);

	@Query("SELECT AVG(r.rating) FROM Review r WHERE r.book.id = :bookId")
	Double findAverageRatingByBookId(@Param("bookId") Long bookId);

	long countByBookId(Long bookId);
	
	@EntityGraph(attributePaths = {"user", "book"})
	List<Review> findByUserIdOrderByCreatedAtDesc(Long userId);

	/**
	 * Media e numero di recensioni di piu' libri con una sola query.
	 * Gli alias (AS bookId, average, count) devono corrispondere ai getter di RatingStats.
	 * I libri senza recensioni non compaiono nel risultato.
	 */
	@Query("""
			SELECT r.book.id AS bookId, AVG(r.rating) AS average, COUNT(r) AS count
			FROM Review r
			WHERE r.book.id IN :bookIds
			GROUP BY r.book.id
			""")
	List<RatingStats> findRatingStatsByBookIds(@Param("bookIds") Collection<Long> bookIds);

	/** Proiezione: Spring crea l'oggetto da solo leggendo gli alias della query. */
	interface RatingStats {
		Long getBookId();
		Double getAverage();
		Long getCount();
	}
	
}
