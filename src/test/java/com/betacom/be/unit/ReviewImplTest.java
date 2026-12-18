package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.betacom.be.DTO.input.ReviewReq;
import com.betacom.be.DTO.output.ReviewDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Review;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IReviewRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.implementations.ReviewImpl;

/** Unit test di ReviewImpl (Mockito, nessun contesto Spring). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewImplTest {

	@Mock private IReviewRepository reviewRepository;
	@Mock private IBookRepository bookRepository;
	@Mock private IUserRepository userRepository;
	@Mock private IOrderItemRepository orderItemRepository;
	@InjectMocks private ReviewImpl impl;

	private User user(long id) {
		User u = new User();
		u.setId(id);
		u.setUsername("user" + id);
		return u;
	}

	private Book approvedBook(long id) {
		Book b = new Book();
		b.setId(id);
		b.setTitle("Libro " + id);
		b.setFormat(BookFormat.PHYSICAL);
		b.setStatus(BooksStatus.APPROVED);
		return b;
	}

	private Book bookOwnedByAuthorUser(long id, long authorUserId) {
		Book b = approvedBook(id);
		Author a = new Author();
		a.setId(500L);
		a.setUser(user(authorUserId));
		b.getAuthors().add(a);
		return b;
	}

	private Review review(long id, long userId, long bookId) {
		Review r = new Review();
		r.setId(id);
		r.setUser(user(userId));
		Book b = new Book();
		b.setId(bookId);
		r.setBook(b);
		r.setRating((short) 4);
		r.setText("Testo");
		r.setCreatedAt(Instant.now());
		return r;
	}

	private ReviewReq req(Long id, short rating, String text) {
		ReviewReq r = new ReviewReq();
		r.setId(id);
		r.setRating(rating);
		r.setText(text);
		return r;
	}

	/* ---------- listByBook ---------- */

	@Test
	void listByBook_bookNotFound_404() {
		when(bookRepository.findById(9L)).thenReturn(java.util.Optional.empty());
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.listByBook(9L, PageRequest.of(0, 10)));
		assertEquals("book not found", ex.getCode());
	}

	@Test
	void listByBook_notApproved_404() {
		Book b = approvedBook(9L);
		b.setStatus(BooksStatus.PENDING);
		when(bookRepository.findById(9L)).thenReturn(java.util.Optional.of(b));
		assertThrows(LibreriaException.class, () -> impl.listByBook(9L, PageRequest.of(0, 10)));
	}

	@Test
	void listByBook_success_mapsPage() {
		when(bookRepository.findById(9L)).thenReturn(java.util.Optional.of(approvedBook(9L)));
		Pageable pg = PageRequest.of(0, 10);
		Page<Review> page = new PageImpl<>(List.of(review(1L, 7L, 9L)), pg, 1);
		when(reviewRepository.findByBookId(9L, pg)).thenReturn(page);

		Page<ReviewDTO> out = impl.listByBook(9L, pg);
		assertEquals(1, out.getTotalElements());
		assertEquals(1L, out.getContent().get(0).getId());
	}

	@Test
	void listMine_mapsList() {
		when(reviewRepository.findByUserIdOrderByCreatedAtDesc(7L))
				.thenReturn(List.of(review(1L, 7L, 9L), review(2L, 7L, 9L)));
		assertEquals(2, impl.listMine(7L).size());
	}

	/* ---------- create ---------- */

	@Test
	void create_ownBook_forbidden() {
		when(bookRepository.findById(9L)).thenReturn(java.util.Optional.of(bookOwnedByAuthorUser(9L, 7L)));
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(7L, 9L, req(null, (short) 5, "ok")));
		assertEquals("review_own_book", ex.getCode());
	}

	@Test
	void create_notPurchasedNorRented_forbidden() {
		when(bookRepository.findById(9L)).thenReturn(java.util.Optional.of(approvedBook(9L)));
		when(orderItemRepository.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
				anyLong(), anyLong(), any(), eq(OrderStatus.CANCELLED))).thenReturn(false);
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(7L, 9L, req(null, (short) 5, "ok")));
		assertEquals("review not owned", ex.getCode());
	}

	@Test
	void create_duplicate_conflict() {
		when(bookRepository.findById(9L)).thenReturn(java.util.Optional.of(approvedBook(9L)));
		when(orderItemRepository.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
				eq(7L), eq(9L), eq(ItemType.PURCHASE), eq(OrderStatus.CANCELLED))).thenReturn(true);
		when(reviewRepository.existsByUserIdAndBookId(7L, 9L)).thenReturn(true);
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(7L, 9L, req(null, (short) 5, "ok")));
		assertEquals("review already exists", ex.getCode());
	}

	@Test
	void create_success() {
		when(bookRepository.findById(9L)).thenReturn(java.util.Optional.of(approvedBook(9L)));
		when(orderItemRepository.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
				eq(7L), eq(9L), eq(ItemType.PURCHASE), eq(OrderStatus.CANCELLED))).thenReturn(true);
		when(reviewRepository.existsByUserIdAndBookId(7L, 9L)).thenReturn(false);
		when(userRepository.getReferenceById(7L)).thenReturn(user(7L));
		when(reviewRepository.save(any(Review.class))).thenAnswer(i -> {
			Review r = i.getArgument(0);
			r.setId(100L);
			return r;
		});

		ReviewDTO dto = impl.create(7L, 9L, req(null, (short) 5, "  bellissimo  "));
		assertEquals(100L, dto.getId());
		assertEquals("bellissimo", dto.getText()); // trim applicato
		verify(reviewRepository).save(any(Review.class));
	}

	/* ---------- update / delete ---------- */

	@Test
	void update_notFound_404() {
		when(reviewRepository.findByIdAndUserId(5L, 7L)).thenReturn(java.util.Optional.empty());
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.update(7L, req(5L, (short) 3, "x")));
		assertEquals("review not found", ex.getCode());
	}

	@Test
	void update_success_changesFields() {
		Review existing = review(5L, 7L, 9L);
		when(reviewRepository.findByIdAndUserId(5L, 7L)).thenReturn(java.util.Optional.of(existing));
		ReviewDTO dto = impl.update(7L, req(5L, (short) 2, " nuovo "));
		assertEquals((short) 2, dto.getRating());
		assertEquals("nuovo", dto.getText());
	}

	@Test
	void deleteMine_notFound_404() {
		when(reviewRepository.findByIdAndUserId(5L, 7L)).thenReturn(java.util.Optional.empty());
		assertThrows(LibreriaException.class, () -> impl.deleteMine(7L, 5L));
	}

	@Test
	void deleteMine_success_deletes() {
		Review existing = review(5L, 7L, 9L);
		when(reviewRepository.findByIdAndUserId(5L, 7L)).thenReturn(java.util.Optional.of(existing));
		impl.deleteMine(7L, 5L);
		verify(reviewRepository).delete(existing);
	}

	@Test
	void deleteAsAdmin_notFound_404() {
		when(reviewRepository.findById(5L)).thenReturn(java.util.Optional.empty());
		assertThrows(LibreriaException.class, () -> impl.deleteAsAdmin(5L));
	}

	@Test
	void deleteAsAdmin_success_deletes() {
		Review existing = review(5L, 7L, 9L);
		when(reviewRepository.findById(5L)).thenReturn(java.util.Optional.of(existing));
		impl.deleteAsAdmin(5L);
		verify(reviewRepository).delete(existing);
	}
}
