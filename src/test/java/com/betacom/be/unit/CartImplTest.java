package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.betacom.be.DTO.input.CartItemsReq;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.CartItem;
import com.betacom.be.models.Rental;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.implementations.CartImpl;

/** Unit test di CartImpl (aggiunta/aggiornamento/rimozione righe carrello, inclusi i rinnovi). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CartImplTest {

	@Mock private ICartItemRepository cartRepo;
	@Mock private IUserRepository userRepo;
	@Mock private IBookRepository bookRepo;
	@Mock private IOrderItemRepository orderItemRepo;
	@Mock private IRentalRepository rentalRepo;
	@InjectMocks private CartImpl impl;

	@BeforeEach
	void cfg() {
		ReflectionTestUtils.setField(impl, "renewalWindowDays", 5);
		when(cartRepo.save(any(CartItem.class))).thenAnswer(i -> {
			CartItem c = i.getArgument(0);
			if (c.getId() == null) c.setId(1000L);
			return c;
		});
		// di default l'utente 1 e' attivo e il libro 10 e' approvato e disponibile
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		when(bookRepo.findById(10L)).thenReturn(Optional.of(book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED, 5)));
	}

	private User user(long id, UserStatus status) {
		User u = new User();
		u.setId(id);
		u.setUsername("u" + id);
		u.setStatus(status);
		return u;
	}

	private Book book(long id, BookFormat format, BooksStatus status, Integer copies) {
		Book b = new Book();
		b.setId(id);
		b.setTitle("Libro " + id);
		b.setFormat(format);
		b.setStatus(status);
		b.setAvailableCopies(copies);
		b.setPurchasePrice(new java.math.BigDecimal("20.00"));
		b.setRentalPrice(new java.math.BigDecimal("5.00"));
		return b;
	}

	private CartItemsReq req(Long bookId, ItemType type, int qty, Long renewalOfRentalId) {
		CartItemsReq r = new CartItemsReq();
		r.setBookId(bookId);
		r.setType(type);
		r.setQuantity(qty);
		r.setRenewalOfRentalId(renewalOfRentalId);
		return r;
	}

	private Rental rental(long id, long bookId, RentalStatus status, Instant dueAt) {
		Rental r = new Rental();
		r.setId(id);
		r.setStatus(status);
		r.setDueAt(dueAt);
		Book b = new Book();
		b.setId(bookId);
		r.setBook(b);
		return r;
	}

	private LibreriaException expect(org.junit.jupiter.api.function.Executable e) {
		return assertThrows(LibreriaException.class, e);
	}

	/* ---------- listByUser ---------- */

	@Test
	void listByUser_notFound_404() {
		when(userRepo.existsById(1L)).thenReturn(false);
		assertEquals("user_not_found", expect(() -> impl.listByUser(1L)).getCode());
	}

	@Test
	void listByUser_success() {
		when(userRepo.existsById(1L)).thenReturn(true);
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L)).thenReturn(List.of());
		assertEquals(0, impl.listByUser(1L).size());
	}

	/* ---------- addItem: validazioni comuni ---------- */

	@Test
	void addItem_userNotActive_forbidden() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.DISABLED)));
		assertEquals("user_not_active", expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 1, null))).getCode());
	}

	@Test
	void addItem_bookNotFound_404() {
		when(bookRepo.findById(10L)).thenReturn(Optional.empty());
		assertEquals("book_not_found", expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 1, null))).getCode());
	}

	@Test
	void addItem_bookNotApproved_conflict() {
		when(bookRepo.findById(10L)).thenReturn(Optional.of(book(10L, BookFormat.PHYSICAL, BooksStatus.PENDING, 5)));
		assertEquals("cart_book_not_available", expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 1, null))).getCode());
	}

	@Test
	void addItem_ownBook_forbidden() {
		Book b = book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED, 5);
		Author a = new Author();
		a.setId(1L);
		a.setUser(user(1L, UserStatus.ACTIVE));
		b.getAuthors().add(a);
		when(bookRepo.findById(10L)).thenReturn(Optional.of(b));
		assertEquals("cart_own_book_not_allowed", expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 1, null))).getCode());
	}

	/* ---------- addItem: acquisto ---------- */

	@Test
	void addPurchase_renewalOnPurchase_throws() {
		assertEquals("cart_renewal_only_for_rental",
				expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 1, 99L))).getCode());
	}

	@Test
	void addPurchase_digital_qtyNot1_throws() {
		when(bookRepo.findById(10L)).thenReturn(Optional.of(book(10L, BookFormat.EBOOK, BooksStatus.APPROVED, null)));
		assertEquals("cart_digital_single_copy",
				expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 2, null))).getCode());
	}

	@Test
	void addPurchase_digital_alreadyPurchased_conflict() {
		when(bookRepo.findById(10L)).thenReturn(Optional.of(book(10L, BookFormat.EBOOK, BooksStatus.APPROVED, null)));
		when(orderItemRepo.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(eq(1L), eq(10L), eq(ItemType.PURCHASE), eq(OrderStatus.CANCELLED)))
				.thenReturn(true);
		assertEquals("cart_digital_already_purchased",
				expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 1, null))).getCode());
	}

	@Test
	void addPurchase_digital_alreadyInCart_conflict() {
		when(bookRepo.findById(10L)).thenReturn(Optional.of(book(10L, BookFormat.EBOOK, BooksStatus.APPROVED, null)));
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.PURCHASE)).thenReturn(Optional.of(new CartItem()));
		assertEquals("cart_digital_already_in_cart",
				expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 1, null))).getCode());
	}

	@Test
	void addPurchase_digital_success() {
		when(bookRepo.findById(10L)).thenReturn(Optional.of(book(10L, BookFormat.EBOOK, BooksStatus.APPROVED, null)));
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.PURCHASE)).thenReturn(Optional.empty());
		impl.addItem(1L, req(10L, ItemType.PURCHASE, 1, null));
		verify(cartRepo).save(any(CartItem.class));
	}

	@Test
	void addPurchase_physical_insufficientCopies_conflict() {
		when(bookRepo.findById(10L)).thenReturn(Optional.of(book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED, 1)));
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.PURCHASE)).thenReturn(Optional.empty());
		assertEquals("cart_insufficient_copies",
				expect(() -> impl.addItem(1L, req(10L, ItemType.PURCHASE, 5, null))).getCode());
	}

	@Test
	void addPurchase_physical_newSuccess() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.PURCHASE)).thenReturn(Optional.empty());
		impl.addItem(1L, req(10L, ItemType.PURCHASE, 2, null));
		verify(cartRepo).save(any(CartItem.class));
	}

	@Test
	void addPurchase_physical_mergeExisting() {
		CartItem existing = new CartItem();
		existing.setId(50L);
		existing.setQuantity(1);
		existing.setBook(book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED, 5));
		existing.setType(ItemType.PURCHASE);
		existing.setUser(user(1L, UserStatus.ACTIVE));
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.PURCHASE)).thenReturn(Optional.of(existing));
		impl.addItem(1L, req(10L, ItemType.PURCHASE, 2, null));
		assertEquals(3, existing.getQuantity());
	}

	/* ---------- addItem: noleggio ---------- */

	@Test
	void addRental_qtyNot1_throws() {
		assertEquals("cart_rental_single_copy",
				expect(() -> impl.addItem(1L, req(10L, ItemType.RENTAL, 2, null))).getCode());
	}

	@Test
	void addRental_alreadyInCart_conflict() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.RENTAL)).thenReturn(Optional.of(new CartItem()));
		assertEquals("cart_rental_already_in_cart",
				expect(() -> impl.addItem(1L, req(10L, ItemType.RENTAL, 1, null))).getCode());
	}

	@Test
	void addRental_new_alreadyInProgress_conflict() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.RENTAL)).thenReturn(Optional.empty());
		when(rentalRepo.existsByUserIdAndBookIdAndStatusIn(eq(1L), eq(10L), any())).thenReturn(true);
		assertEquals("cart_rental_already_in_progress",
				expect(() -> impl.addItem(1L, req(10L, ItemType.RENTAL, 1, null))).getCode());
	}

	@Test
	void addRental_new_success() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.RENTAL)).thenReturn(Optional.empty());
		when(rentalRepo.existsByUserIdAndBookIdAndStatusIn(eq(1L), eq(10L), any())).thenReturn(false);
		impl.addItem(1L, req(10L, ItemType.RENTAL, 1, null));
		verify(cartRepo).save(any(CartItem.class));
	}

	/* ---------- rinnovi (validateRenewal) ---------- */

	@Test
	void addRental_renewal_rentalNotFound_404() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.RENTAL)).thenReturn(Optional.empty());
		when(rentalRepo.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());
		assertEquals("rental_not_found",
				expect(() -> impl.addItem(1L, req(10L, ItemType.RENTAL, 1, 99L))).getCode());
	}

	@Test
	void addRental_renewal_bookMismatch_throws() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.RENTAL)).thenReturn(Optional.empty());
		when(rentalRepo.findByIdAndUserId(99L, 1L))
				.thenReturn(Optional.of(rental(99L, 777L, RentalStatus.ACTIVE, Instant.now().plus(2, ChronoUnit.DAYS))));
		assertEquals("cart_renewal_book_mismatch",
				expect(() -> impl.addItem(1L, req(10L, ItemType.RENTAL, 1, 99L))).getCode());
	}

	@Test
	void addRental_renewal_notActive_conflict() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.RENTAL)).thenReturn(Optional.empty());
		when(rentalRepo.findByIdAndUserId(99L, 1L))
				.thenReturn(Optional.of(rental(99L, 10L, RentalStatus.RESERVED, Instant.now().plus(2, ChronoUnit.DAYS))));
		assertEquals("cart_renewal_only_active",
				expect(() -> impl.addItem(1L, req(10L, ItemType.RENTAL, 1, 99L))).getCode());
	}

	@Test
	void addRental_renewal_outsideWindow_conflict() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.RENTAL)).thenReturn(Optional.empty());
		// scadenza lontana -> finestra non ancora aperta
		when(rentalRepo.findByIdAndUserId(99L, 1L))
				.thenReturn(Optional.of(rental(99L, 10L, RentalStatus.ACTIVE, Instant.now().plus(30, ChronoUnit.DAYS))));
		assertEquals("cart_renewal_outside_window",
				expect(() -> impl.addItem(1L, req(10L, ItemType.RENTAL, 1, 99L))).getCode());
	}

	@Test
	void addRental_renewal_success() {
		when(cartRepo.findByUserIdAndBookIdAndType(1L, 10L, ItemType.RENTAL)).thenReturn(Optional.empty());
		when(rentalRepo.findByIdAndUserId(99L, 1L))
				.thenReturn(Optional.of(rental(99L, 10L, RentalStatus.ACTIVE, Instant.now().plus(2, ChronoUnit.DAYS))));
		when(rentalRepo.findByPreviousRentalId(99L)).thenReturn(Optional.empty());
		when(cartRepo.existsByRenewalOfRentalId(99L)).thenReturn(false);
		impl.addItem(1L, req(10L, ItemType.RENTAL, 1, 99L));
		verify(cartRepo).save(any(CartItem.class));
	}

	/* ---------- updateQuantity / remove / clear ---------- */

	@Test
	void updateQuantity_rental_qtyNot1_throws() {
		CartItem item = new CartItem();
		item.setId(5L);
		item.setType(ItemType.RENTAL);
		item.setBook(book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED, 5));
		item.setUser(user(1L, UserStatus.ACTIVE));
		when(cartRepo.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(item));
		CartItemsReq r = req(10L, ItemType.RENTAL, 3, null);
		r.setId(5L);
		assertEquals("cart_rental_single_copy", expect(() -> impl.updateQuantity(1L, r)).getCode());
	}

	@Test
	void updateQuantity_physical_insufficient_conflict() {
		CartItem item = new CartItem();
		item.setId(5L);
		item.setType(ItemType.PURCHASE);
		item.setBook(book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED, 2));
		item.setUser(user(1L, UserStatus.ACTIVE));
		when(cartRepo.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(item));
		CartItemsReq r = req(10L, ItemType.PURCHASE, 5, null);
		r.setId(5L);
		assertEquals("cart_insufficient_copies", expect(() -> impl.updateQuantity(1L, r)).getCode());
	}

	@Test
	void updateQuantity_success() {
		CartItem item = new CartItem();
		item.setId(5L);
		item.setType(ItemType.PURCHASE);
		item.setBook(book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED, 10));
		item.setUser(user(1L, UserStatus.ACTIVE));
		when(cartRepo.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(item));
		CartItemsReq r = req(10L, ItemType.PURCHASE, 3, null);
		r.setId(5L);
		impl.updateQuantity(1L, r);
		assertEquals(3, item.getQuantity());
	}

	@Test
	void removeItem_notFound_404() {
		when(cartRepo.findByIdAndUserId(5L, 1L)).thenReturn(Optional.empty());
		assertEquals("cart_item_not_found", expect(() -> impl.removeItem(1L, 5L)).getCode());
	}

	@Test
	void removeItem_success() {
		CartItem item = new CartItem();
		item.setId(5L);
		when(cartRepo.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(item));
		impl.removeItem(1L, 5L);
		verify(cartRepo).delete(item);
	}

	@Test
	void clearCart_success() {
		impl.clearCart(1L);
		verify(cartRepo).deleteByUserId(1L);
	}
}
