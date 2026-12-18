package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.betacom.be.DTO.output.ReviewMessageDTO;
import com.betacom.be.mapper.ReviewMessageMap;
import com.betacom.be.models.Review;
import com.betacom.be.models.ReviewMessage;
import com.betacom.be.models.User;

/** Unit test del mapper ReviewMessageMap (incluso il flag fromReviewer). */
class ReviewMessageMapTest {

	private ReviewMessage message(long id, long senderId, String senderName) {
		Review r = new Review();
		r.setId(50L);

		User sender = new User();
		sender.setId(senderId);
		sender.setUsername(senderName);

		ReviewMessage m = new ReviewMessage();
		m.setId(id);
		m.setReview(r);
		m.setSender(sender);
		m.setText("Ciao");
		m.setCreatedAt(Instant.parse("2024-03-01T09:00:00Z"));
		m.setUpdatedAt(null);
		return m;
	}

	@Test
	void fromReviewer_trueWhenSenderIsTheReviewer() {
		Long reviewerId = 7L;
		ReviewMessageDTO dto = ReviewMessageMap.buildReviewMessageDTO(message(1L, 7L, "mario"), reviewerId);
		assertEquals(1L, dto.getId());
		assertEquals(50L, dto.getReviewId());
		assertEquals(7L, dto.getSenderId());
		assertEquals("mario", dto.getSenderUsername());
		assertEquals("Ciao", dto.getText());
		assertTrue(dto.isFromReviewer());
	}

	@Test
	void fromReviewer_falseWhenSenderIsSomeoneElse() {
		Long reviewerId = 7L;
		ReviewMessageDTO dto = ReviewMessageMap.buildReviewMessageDTO(message(2L, 99L, "autore"), reviewerId);
		assertFalse(dto.isFromReviewer());
	}

	@Test
	void buildList_mapsEachWithFlag() {
		Long reviewerId = 7L;
		List<ReviewMessageDTO> list = ReviewMessageMap.buildReviewMessageDTOList(
				List.of(message(1L, 7L, "mario"), message(2L, 99L, "autore")), reviewerId);
		assertEquals(2, list.size());
		assertTrue(list.get(0).isFromReviewer());
		assertFalse(list.get(1).isFromReviewer());
	}
}
