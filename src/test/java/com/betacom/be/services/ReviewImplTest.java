package com.betacom.be.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.betacom.be.DTO.input.ReviewMessageReq;
import com.betacom.be.DTO.input.ReviewReq;
import com.betacom.be.DTO.output.ReviewMessageDTO;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Review;
import com.betacom.be.models.ReviewMessage;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IReviewMessageRepository;
import com.betacom.be.repositories.IReviewRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.implementations.ReviewImpl;

/**
 * Test unitari (Mockito) sulle regole di business delle recensioni: V5 (acquisto/noleggio),
 * V6 (autore sui propri libri), V7 (conversazione), unicita' e proprieta'.
 * Nessun DB: i repository sono mockati.
 */
@ExtendWith(MockitoExtension.class)
class ReviewImplTest {

	@Mock private IReviewRepository reviewRepo;
	@Mock private IReviewMessageRepository reviewMessageRepo;
	@Mock private IBookRepository bookRepo;
	@Mock private IUserRepository userRepo;
	@Mock private IOrderItemRepository orderItemRepo;
	@Mock private IRentalRepository rentalRepo;

	@InjectMocks private ReviewImpl service;

	/* ---------- helper ---------- */

	private User user(Long id, String username) {
		User u = new User();
		u.setId(id);
		u.setUsername(username);
		return u;
	}

	/** Libro con eventuali autori collegati (ognuno con il proprio User). */
	private Book book(Long id, User... authors) {
		Book b = new Book();
		b.setId(id);
		for (User au : authors) {
			Author a = new Author();
			a.setUser(au);
			b.getAuthors().add(a);
		}
		return b;
	}

	private Review review(Long id, User reviewer, Book book) {
		Review r = new Review();
		r.setId(id);
		r.setUser(reviewer);
		r.setBook(book);
		return r;
	}

	private ReviewReq reviewReq(Short rating, String text) {
		ReviewReq req = new ReviewReq();
		req.setRating(rating);
		req.setText(text);
		return req;
	}

	private ReviewMessageReq msgReq(String text) {
		ReviewMessageReq req = new ReviewMessageReq();
		req.setText(text);
		return req;
	}

	/* ===================== CREATE ===================== */

	@Test
	void create_ok_quandoAcquistatoENonAutore() throws Exception {
		User u = user(1L, "mario");
		Book b = book(10L, user(99L, "autore")); // autore diverso dal recensore
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(bookRepo.findById(10L)).thenReturn(Optional.of(b));
		when(orderItemRepo.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
				1L, 10L, ItemType.PURCHASE, OrderStatus.CANCELLED)).thenReturn(true);
		when(reviewRepo.existsByUserIdAndBookId(1L, 10L)).thenReturn(false);

		var dto = service.create(10L, 1L, reviewReq((short) 5, "bello"));

		assertThat(dto.getBookId()).isEqualTo(10L);
		assertThat(dto.getUserId()).isEqualTo(1L);
		assertThat(dto.getRating()).isEqualTo((short) 5);
		verify(reviewRepo).save(org.mockito.ArgumentMatchers.any(Review.class));
	}

	@Test
	void create_v6_autoreNonRecensisceIProprioLibro() {
		User u = user(1L, "mario");
		Book b = book(10L, u); // il recensore e' anche autore del libro
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(bookRepo.findById(10L)).thenReturn(Optional.of(b));

		assertThatThrownBy(() -> service.create(10L, 1L, reviewReq((short) 4, "x")))
				.isInstanceOf(Exception.class)
				.hasMessageContaining("tuo libro");

		verify(reviewRepo, never()).save(org.mockito.ArgumentMatchers.any());
	}

	@Test
	void create_v5_senzaAcquistoNeNoleggio() {
		User u = user(1L, "mario");
		Book b = book(10L, user(99L, "autore"));
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(bookRepo.findById(10L)).thenReturn(Optional.of(b));
		// orderItemRepo e rentalRepo ritornano false di default -> niente possesso

		assertThatThrownBy(() -> service.create(10L, 1L, reviewReq((short) 4, "x")))
				.isInstanceOf(Exception.class)
				.hasMessageContaining("acquistato o noleggiato");
	}

	@Test
	void create_unique_unaRecensionePerUtenteLibro() {
		User u = user(1L, "mario");
		Book b = book(10L, user(99L, "autore"));
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(bookRepo.findById(10L)).thenReturn(Optional.of(b));
		when(orderItemRepo.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
				1L, 10L, ItemType.PURCHASE, OrderStatus.CANCELLED)).thenReturn(true);
		when(reviewRepo.existsByUserIdAndBookId(1L, 10L)).thenReturn(true);

		assertThatThrownBy(() -> service.create(10L, 1L, reviewReq((short) 4, "x")))
				.isInstanceOf(Exception.class)
				.hasMessageContaining("gia' recensito");
	}

	/* ===================== UPDATE ===================== */

	@Test
	void update_soloLaPropriaRecensione() {
		ReviewReq req = reviewReq((short) 3, "modifica");
		req.setId(5L);
		when(reviewRepo.findByIdAndUserId(5L, 1L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.update(1L, req))
				.isInstanceOf(Exception.class)
				.hasMessageContaining("non trovata");
	}

	/* ===================== CONVERSAZIONE (V7) ===================== */

	@Test
	void addMessage_primoMessaggioDeveEssereDellAutore() {
		User recensore = user(1L, "mario");
		Book b = book(10L, user(99L, "autore"));
		Review r = review(5L, recensore, b);
		when(reviewRepo.findById(5L)).thenReturn(Optional.of(r));
		when(userRepo.findById(1L)).thenReturn(Optional.of(recensore)); // scrive il recensore
		when(reviewMessageRepo.findFirstByReviewIdOrderByCreatedAtDescIdDesc(5L))
				.thenReturn(Optional.empty()); // conversazione vuota

		assertThatThrownBy(() -> service.addMessage(5L, 1L, msgReq("ciao")))
				.isInstanceOf(Exception.class)
				.hasMessageContaining("primo messaggio");
	}

	@Test
	void addMessage_soloRecensoreOAutore() {
		User recensore = user(1L, "mario");
		User autore = user(99L, "autore");
		User estraneo = user(42L, "intruso");
		Book b = book(10L, autore);
		Review r = review(5L, recensore, b);
		when(reviewRepo.findById(5L)).thenReturn(Optional.of(r));
		when(userRepo.findById(42L)).thenReturn(Optional.of(estraneo));

		assertThatThrownBy(() -> service.addMessage(5L, 42L, msgReq("intruso")))
				.isInstanceOf(Exception.class)
				.hasMessageContaining("recensore o l'autore");
	}

	@Test
	void addMessage_alternanza_nienteDueDiFila() {
		User recensore = user(1L, "mario");
		User autore = user(99L, "autore");
		Book b = book(10L, autore);
		Review r = review(5L, recensore, b);
		ReviewMessage ultimo = new ReviewMessage();
		ultimo.setSender(autore); // l'ultimo messaggio e' dell'autore
		when(reviewRepo.findById(5L)).thenReturn(Optional.of(r));
		when(userRepo.findById(99L)).thenReturn(Optional.of(autore)); // riscrive l'autore
		when(reviewMessageRepo.findFirstByReviewIdOrderByCreatedAtDescIdDesc(5L))
				.thenReturn(Optional.of(ultimo));

		assertThatThrownBy(() -> service.addMessage(5L, 99L, msgReq("ancora io")))
				.isInstanceOf(Exception.class)
				.hasMessageContaining("attendere");
	}

	@Test
	void addMessage_ok_autoreApreLaConversazione() throws Exception {
		User recensore = user(1L, "mario");
		User autore = user(99L, "autore");
		Book b = book(10L, autore);
		Review r = review(5L, recensore, b);
		when(reviewRepo.findById(5L)).thenReturn(Optional.of(r));
		when(userRepo.findById(99L)).thenReturn(Optional.of(autore));
		when(reviewMessageRepo.findFirstByReviewIdOrderByCreatedAtDescIdDesc(5L))
				.thenReturn(Optional.empty());

		ReviewMessageDTO dto = service.addMessage(5L, 99L, msgReq("grazie della recensione"));

		assertThat(dto.getSenderId()).isEqualTo(99L);
		assertThat(dto.isFromReviewer()).isFalse();
		verify(reviewMessageRepo).save(org.mockito.ArgumentMatchers.any(ReviewMessage.class));
	}

	/* ===================== LETTURA ===================== */

	@Test
	void averageRating_libroInesistente() {
		when(bookRepo.existsById(77L)).thenReturn(false);

		assertThatThrownBy(() -> service.averageRating(77L))
				.isInstanceOf(Exception.class)
				.hasMessageContaining("Libro non trovato");
	}
}
