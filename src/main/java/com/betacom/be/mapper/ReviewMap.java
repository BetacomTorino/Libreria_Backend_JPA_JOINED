package com.betacom.be.mapper;

import java.util.List;

import com.betacom.be.DTO.output.ReviewDTO;
import com.betacom.be.models.Review;

public final class ReviewMap {
	
	private ReviewMap() {}

	public static ReviewDTO buildReviewDTO(Review r) {
		return ReviewDTO.builder()
				.id(r.getId())
				.bookId(r.getBook().getId())
				.userId(r.getUser().getId())
				.username(r.getUser().getUsername())
				.rating(r.getRating())
				.text(r.getText())
				.createdAt(r.getCreatedAt())
				.updatedAt(r.getUpdatedAt())
				.build();
	}

	public static List<ReviewDTO> buildReviewDTOList(List<Review> lR) {
		return lR.stream()
				.map(ReviewMap::buildReviewDTO)
				.toList();
	}
}