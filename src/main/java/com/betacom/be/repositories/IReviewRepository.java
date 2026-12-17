package com.betacom.be.repositories;

import java.util.List;
import java.util.Optional;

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
	

	
	@EntityGraph(attributePaths = {"user", "book"})
	List<Review> findByUserIdOrderByCreatedAtDesc(Long userId);
	
}
