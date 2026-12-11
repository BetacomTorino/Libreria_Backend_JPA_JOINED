package com.betacom.be.DTO.output;

import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ReviewMessageDTO {

	private Long id;
	private Long reviewId;
	private Long senderId;
	private String senderUsername;
	private boolean fromReviewer;
	private String text;
	private Instant createdAt;
	private Instant updatedAt;
}