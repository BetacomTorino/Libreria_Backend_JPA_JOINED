package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.betacom.be.DTO.output.ReviewDTO;
import com.betacom.be.mapper.ReviewMap;
import com.betacom.be.models.Book;
import com.betacom.be.models.Review;
import com.betacom.be.models.User;

/** Unit test del mapper ReviewMap. */
class ReviewMapTest {

	private Review review(long id) {
		User u = new User();
		u.setId(7L);
		u.setUsername("mario");

		Book b = new Book();
		b.setId(99L);

		Review r = new Review();
		r.setId(id);
		r.setUser(u);
		r.setBook(b);
		r.setRating((short) 4);
		r.setText("Molto bello");
		r.setCreatedAt(Instant.parse("2024-02-01T09:00:00Z"));
		r.setUpdatedAt(Instant.parse("2024-02-02T09:00:00Z"));
		return r;
	}

	@Test
	void buildReviewDTO_mapsAllFields() {
		ReviewDTO dto = ReviewMap.buildReviewDTO(review(1L));
		assertEquals(1L, dto.getId());
		assertEquals(99L, dto.getBookId());
		assertEquals(7L, dto.getUserId());
		assertEquals("mario", dto.getUsername());
		assertEquals((short) 4, dto.getRating());
		assertEquals("Molto bello", dto.getText());
		assertEquals(Instant.parse("2024-02-01T09:00:00Z"), dto.getCreatedAt());
		assertEquals(Instant.parse("2024-02-02T09:00:00Z"), dto.getUpdatedAt());
	}

	@Test
	void buildReviewDTOList_mapsEach() {
		List<ReviewDTO> list = ReviewMap.buildReviewDTOList(List.of(review(1L), review(2L)));
		assertEquals(2, list.size());
		assertEquals(1L, list.get(0).getId());
		assertEquals(2L, list.get(1).getId());
	}
}
