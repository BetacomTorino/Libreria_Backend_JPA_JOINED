package com.betacom.be.mapper;

import java.util.List;
import java.util.Objects;

import com.betacom.be.DTO.output.ReviewMessageDTO;
import com.betacom.be.models.ReviewMessage;

public final class ReviewMessageMap {
	
	private ReviewMessageMap() {};

	public static ReviewMessageDTO buildReviewMessageDTO(ReviewMessage m, Long reviewerId) {
		return ReviewMessageDTO.builder()
				.id(m.getId())
				.reviewId(m.getReview().getId())
				.senderId(m.getSender().getId())
				.senderUsername(m.getSender().getUsername())
				.fromReviewer(Objects.equals(m.getSender().getId(), reviewerId))
				.text(m.getText())
				.createdAt(m.getCreatedAt())
				.updatedAt(m.getUpdatedAt())
				.build();
	}

	public static List<ReviewMessageDTO> buildReviewMessageDTOList(List<ReviewMessage> lM, Long reviewerId) {
		return lM.stream()
				.map(m -> buildReviewMessageDTO(m, reviewerId))
				.toList();
	}
}