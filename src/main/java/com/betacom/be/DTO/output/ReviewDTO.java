package com.betacom.be.DTO.output;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class ReviewDTO {

	private Long id;
	private Long bookId;
	private Long userId;
	private String username;
	private Short rating;
	private String text;
	private Instant createdAt;
	private Instant updatedAt;
}
