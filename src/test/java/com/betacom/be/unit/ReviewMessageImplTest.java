package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.betacom.be.DTO.input.ReviewMessageReq;
import com.betacom.be.DTO.output.ReviewMessageDTO;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Review;
import com.betacom.be.models.ReviewMessage;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IReviewMessageRepository;
import com.betacom.be.repositories.IReviewRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.implementations.ReviewMessageImpl;

/** Unit test di ReviewMessageImpl (regole V7 sulla conversazione). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewMessageImplTest {

	@Mock private IReviewMessageRepository messageRepository;
	@Mock private IReviewRepository reviewRepository;
	@Mock private IUserRepository userRepository;
	@InjectMocks private ReviewMessageImpl impl;

	private static final long REVIEW_ID = 50L;
	private static final long REVIEWER_ID = 7L;
	private static final long AUTHOR_USER_ID = 9L;

	private User user(long id) {
		User u = new User();
		u.setId(id);
		u.setUsername("user" + id);
		return u;
	}

	/** Recensione con recensore 7 e un autore collegato all'utente 9. */
	private Review review() {
		Book b = new Book();
		b.setId(99L);
		Author a = new Author();
		a.setId(500L);
		a.setUser(user(AUTHOR_USER_ID));
		b.getAuthors().add(a);

		Review r = new Review();
		r.setId(REVIEW_ID);
		r.setUser(user(REVIEWER_ID));
		r.setBook(b);
		return r;
	}

	private ReviewMessage message(long id, long senderId) {
		ReviewMessage m = new ReviewMessage();
		m.setId(id);
		m.setReview(review());
		m.setSender(user(senderId));
		m.setText("testo");
		m.setCreatedAt(Instant.now());
		return m;
	}

	private ReviewMessageReq req(Long id, String text) {
		ReviewMessageReq r = new ReviewMessageReq();
		r.setId(id);
		r.setText(text);
		return r;
	}

	/* ---------- listByReview ---------- */

	@Test
	void listByReview_notFound_404() {
		when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.empty());
		LibreriaException ex = assertThrows(LibreriaException.class, () -> impl.listByReview(REVIEW_ID));
		assertEquals("review_not_found", ex.getCode());
	}

	@Test
	void listByReview_success_mapsWithReviewerFlag() {
		when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(review()));
		when(messageRepository.findByReviewIdOrderByCreatedAtAscIdAsc(REVIEW_ID))
				.thenReturn(List.of(message(1L, AUTHOR_USER_ID), message(2L, REVIEWER_ID)));
		List<ReviewMessageDTO> out = impl.listByReview(REVIEW_ID);
		assertEquals(2, out.size());
		assertEquals(false, out.get(0).isFromReviewer()); // autore
		assertEquals(true, out.get(1).isFromReviewer());   // recensore
	}

	/* ---------- create ---------- */

	@Test
	void create_notParticipant_forbidden() {
		when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(review()));
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(55L, REVIEW_ID, req(null, "ciao")));
		assertEquals("review message not participant", ex.getCode());
	}

	@Test
	void create_firstMessageMustBeAuthor_forbiddenForReviewer() {
		when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(review()));
		when(messageRepository.findFirstByReviewIdOrderByCreatedAtDescIdDesc(REVIEW_ID)).thenReturn(Optional.empty());
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(REVIEWER_ID, REVIEW_ID, req(null, "ciao")));
		assertEquals("review message author first", ex.getCode());
	}

	@Test
	void create_firstMessageByAuthor_success() {
		when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(review()));
		when(messageRepository.findFirstByReviewIdOrderByCreatedAtDescIdDesc(REVIEW_ID)).thenReturn(Optional.empty());
		when(userRepository.getReferenceById(AUTHOR_USER_ID)).thenReturn(user(AUTHOR_USER_ID));
		when(messageRepository.save(any(ReviewMessage.class))).thenAnswer(i -> {
			ReviewMessage m = i.getArgument(0);
			m.setId(10L);
			return m;
		});
		ReviewMessageDTO dto = impl.create(AUTHOR_USER_ID, REVIEW_ID, req(null, " primo "));
		assertEquals(10L, dto.getId());
		assertEquals(false, dto.isFromReviewer());
	}

	@Test
	void create_twoInARow_sameSender_conflict() {
		when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(review()));
		// ultimo messaggio inviato dall'autore; ora riscrive ancora l'autore
		when(messageRepository.findFirstByReviewIdOrderByCreatedAtDescIdDesc(REVIEW_ID))
				.thenReturn(Optional.of(message(3L, AUTHOR_USER_ID)));
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(AUTHOR_USER_ID, REVIEW_ID, req(null, "ancora io")));
		assertEquals("review message wait reply", ex.getCode());
	}

	@Test
	void create_alternation_ok_reviewerAfterAuthor() {
		when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(review()));
		when(messageRepository.findFirstByReviewIdOrderByCreatedAtDescIdDesc(REVIEW_ID))
				.thenReturn(Optional.of(message(3L, AUTHOR_USER_ID)));
		when(userRepository.getReferenceById(REVIEWER_ID)).thenReturn(user(REVIEWER_ID));
		when(messageRepository.save(any(ReviewMessage.class))).thenAnswer(i -> {
			ReviewMessage m = i.getArgument(0);
			m.setId(11L);
			return m;
		});
		ReviewMessageDTO dto = impl.create(REVIEWER_ID, REVIEW_ID, req(null, "rispondo"));
		assertEquals(11L, dto.getId());
		assertEquals(true, dto.isFromReviewer());
	}

	/* ---------- update ---------- */

	@Test
	void update_notFound_404() {
		when(messageRepository.findByIdAndSenderId(5L, REVIEWER_ID)).thenReturn(Optional.empty());
		assertThrows(LibreriaException.class, () -> impl.update(REVIEWER_ID, req(5L, "x")));
	}

	@Test
	void update_notLastMessage_conflict() {
		ReviewMessage mine = message(5L, REVIEWER_ID);
		when(messageRepository.findByIdAndSenderId(5L, REVIEWER_ID)).thenReturn(Optional.of(mine));
		when(messageRepository.findFirstByReviewIdOrderByCreatedAtDescIdDesc(REVIEW_ID))
				.thenReturn(Optional.of(message(6L, AUTHOR_USER_ID))); // l'ultimo e' un altro
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.update(REVIEWER_ID, req(5L, "modifica")));
		assertEquals("review message not last", ex.getCode());
	}

	@Test
	void update_success_changesText() {
		ReviewMessage mine = message(5L, REVIEWER_ID);
		when(messageRepository.findByIdAndSenderId(5L, REVIEWER_ID)).thenReturn(Optional.of(mine));
		when(messageRepository.findFirstByReviewIdOrderByCreatedAtDescIdDesc(REVIEW_ID))
				.thenReturn(Optional.of(mine)); // e' l'ultimo
		ReviewMessageDTO dto = impl.update(REVIEWER_ID, req(5L, " aggiornato "));
		assertEquals("aggiornato", dto.getText());
	}

	/* ---------- deleteAsAdmin ---------- */

	@Test
	void deleteAsAdmin_notFound_404() {
		when(messageRepository.findById(5L)).thenReturn(Optional.empty());
		assertThrows(LibreriaException.class, () -> impl.deleteAsAdmin(5L));
	}

	@Test
	void deleteAsAdmin_success_deletes() {
		ReviewMessage m = message(5L, REVIEWER_ID);
		when(messageRepository.findById(5L)).thenReturn(Optional.of(m));
		impl.deleteAsAdmin(5L);
		verify(messageRepository).delete(m);
	}
}
