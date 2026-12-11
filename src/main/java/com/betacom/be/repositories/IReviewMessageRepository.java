package com.betacom.be.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.models.ReviewMessage;

public interface IReviewMessageRepository extends JpaRepository<ReviewMessage, Long> {

	@EntityGraph(attributePaths = "sender")
	List<ReviewMessage> findByReviewIdOrderByCreatedAtAscIdAsc(Long reviewId);

	Optional<ReviewMessage> findFirstByReviewIdOrderByCreatedAtDescIdDesc(Long reviewId);
	
	Optional<ReviewMessage> findByIdAndSenderId(Long id, Long senderId);
}
