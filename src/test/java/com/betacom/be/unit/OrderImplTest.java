package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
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

import com.betacom.be.DTO.input.CheckoutReq;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.DeliveryMethod;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Address;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.CartItem;
import com.betacom.be.models.Order;
import com.betacom.be.models.OrderItem;
import com.betacom.be.models.Rental;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IOrderRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.implementations.OrderImpl;
import com.betacom.be.services.interfaces.IRentalServices;

/** Unit test di OrderImpl (checkout, transizioni di stato, annullamento). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderImplTest {

	@Mock private IOrderRepository orderRepo;
	@Mock private IOrderItemRepository orderItemRepo;
	@Mock private ICartItemRepository cartRepo;
	@Mock private IBookRepository bookRepo;
	@Mock private IUserRepository userRepo;
	@Mock private IRentalRepository rentalRepo;
	@Mock private IRentalServices rentalService;
	@InjectMocks private OrderImpl impl;

	@BeforeEach
	void cfg() {
		// saveAndFlush assegna l'id e restituisce l'ordine
		when(orderRepo.saveAndFlush(any(Order.class))).thenAnswer(i -> {
			Order o = i.getArgument(0);
			o.setId(500L);
			return o;
		});
	}

	/* ---------- helper ---------- */

	private User user(long id, UserStatus status) {
		User u = new User();
		u.setId(id);
		u.setUsername("user" + id);
		u.setStatus(status);
		u.setAddress(new Address("Via Roma 1", "Torino", "10100", "to"));
		return u;
	}

	private Book book(long id, BookFormat format, BooksStatus status) {
		Book b = new Book();
		b.setId(id);
		b.setTitle("Libro " + id);
		b.setFormat(format);
		b.setStatus(status);
		b.setPurchasePrice(new BigDecimal("20.00"));
		b.setRentalPrice(new BigDecimal("5.00"));
		b.setAvailableCopies(format == BookFormat.PHYSICAL ? 5 : null);
		return b;
	}

	private CartItem cart(User u, Book b, ItemType type, int qty) {
		CartItem ci = new CartItem();
		ci.setUser(u);
		ci.setBook(b);
		ci.setType(type);
		ci.setQuantity(qty);
		ci.setCreatedAt(Instant.now());
		return ci;
	}

	private CheckoutReq checkout(DeliveryMethod dm, boolean withShipping) {
		CheckoutReq r = new CheckoutReq();
		r.setCardNumber("4111111111111111");
		r.setDeliveryMethod(dm);
		if (withShipping) {
			r.setShippingStreet("Via Milano 5");
			r.setShippingCity("Milano");
			r.setShippingZipCode("20100");
			r.setShippingProvince("mi");
		}
		return r;
	}

	private LibreriaException expect(org.junit.jupiter.api.function.Executable e) {
		return assertThrows(LibreriaException.class, e);
	}

	/* ===================== checkout: validazioni ===================== */

	@Test
	void checkout_userNotFound_404() {
		when(userRepo.findById(1L)).thenReturn(Optional.empty());
		assertEquals("user_not_found", expect(() -> impl.checkout(1L, checkout(null, false))).getCode());
	}

	@Test
	void checkout_userNotActive_forbidden() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.DISABLED)));
		assertEquals("user_not_active", expect(() -> impl.checkout(1L, checkout(null, false))).getCode());
	}

	@Test
	void checkout_cartEmpty_throws() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L)).thenReturn(List.of());
		assertEquals("order_cart_empty", expect(() -> impl.checkout(1L, checkout(null, false))).getCode());
	}

	@Test
	void checkout_bookNotApproved_conflict() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.PHYSICAL, BooksStatus.PENDING), ItemType.PURCHASE, 1)));
		assertEquals("order_book_not_available", expect(() -> impl.checkout(1L, checkout(DeliveryMethod.SHIPPING, true))).getCode());
	}

	@Test
	void checkout_ownBook_forbidden() {
		User u = user(1L, UserStatus.ACTIVE);
		Book b = book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED);
		Author a = new Author();
		a.setId(1L);
		a.setUser(u); // l'utente e' autore del libro
		b.getAuthors().add(a);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L)).thenReturn(List.of(cart(u, b, ItemType.PURCHASE, 1)));
		assertEquals("order_own_book_not_allowed", expect(() -> impl.checkout(1L, checkout(DeliveryMethod.SHIPPING, true))).getCode());
	}

	@Test
	void checkout_digitalPurchaseQtyNot1_throws() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.EBOOK, BooksStatus.APPROVED), ItemType.PURCHASE, 2)));
		assertEquals("order_digital_single_copy", expect(() -> impl.checkout(1L, checkout(null, false))).getCode());
	}

	@Test
	void checkout_digitalAlreadyPurchased_conflict() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.EBOOK, BooksStatus.APPROVED), ItemType.PURCHASE, 1)));
		when(orderItemRepo.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(eq(1L), eq(10L), eq(ItemType.PURCHASE), eq(OrderStatus.CANCELLED)))
				.thenReturn(true);
		assertEquals("order_digital_already_purchased", expect(() -> impl.checkout(1L, checkout(null, false))).getCode());
	}

	@Test
	void checkout_insufficientCopies_conflict() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED), ItemType.PURCHASE, 1)));
		when(bookRepo.decreaseAvailableCopies(eq(10L), anyInt())).thenReturn(0); // nessuna copia scalata
		assertEquals("order_insufficient_copies", expect(() -> impl.checkout(1L, checkout(DeliveryMethod.SHIPPING, true))).getCode());
	}

	@Test
	void checkout_deliveryMethodRequired_whenPhysical() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED), ItemType.PURCHASE, 1)));
		when(bookRepo.decreaseAvailableCopies(eq(10L), anyInt())).thenReturn(1);
		assertEquals("order_delivery_method_required", expect(() -> impl.checkout(1L, checkout(null, false))).getCode());
	}

	@Test
	void checkout_shippingAddressIncomplete_throws() {
		User u = user(1L, UserStatus.ACTIVE);
		u.setAddress(null); // nessun indirizzo nel profilo e nessuno nella richiesta
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED), ItemType.PURCHASE, 1)));
		when(bookRepo.decreaseAvailableCopies(eq(10L), anyInt())).thenReturn(1);
		assertEquals("order_shipping_address_incomplete",
				expect(() -> impl.checkout(1L, checkout(DeliveryMethod.SHIPPING, false))).getCode());
	}

	/* ===================== checkout: successo ===================== */

	@Test
	void checkout_physicalPurchase_shipping_ok() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED), ItemType.PURCHASE, 2)));
		when(bookRepo.decreaseAvailableCopies(eq(10L), anyInt())).thenReturn(1);

		var dto = impl.checkout(1L, checkout(DeliveryMethod.SHIPPING, true));
		assertEquals(OrderStatus.PAID, dto.getStatus());
		assertEquals(0, dto.getTotalAmount().compareTo(new BigDecimal("40.00"))); // 20 * 2
		assertEquals("MI", dto.getShippingProvince()); // provincia maiuscola
		verify(cartRepo).deleteAll(any());
	}

	@Test
	void checkout_digitalPurchase_noDelivery_ok() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.EBOOK, BooksStatus.APPROVED), ItemType.PURCHASE, 1)));

		var dto = impl.checkout(1L, checkout(null, false));
		assertEquals(OrderStatus.PAID, dto.getStatus());
		// digitale: nessuna consegna
		org.junit.jupiter.api.Assertions.assertEquals(null, dto.getDeliveryMethod());
	}

	@Test
	void checkout_storePickup_ok() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED), ItemType.PURCHASE, 1)));
		when(bookRepo.decreaseAvailableCopies(eq(10L), anyInt())).thenReturn(1);

		var dto = impl.checkout(1L, checkout(DeliveryMethod.STORE_PICKUP, false));
		assertEquals(DeliveryMethod.STORE_PICKUP, dto.getDeliveryMethod());
	}

	@Test
	void checkout_rental_callsRentalService() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		when(cartRepo.findByUserIdOrderByCreatedAtAsc(1L))
				.thenReturn(List.of(cart(u, book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED), ItemType.RENTAL, 1)));
		when(bookRepo.decreaseAvailableCopies(eq(10L), anyInt())).thenReturn(1);

		impl.checkout(1L, checkout(null, false)); // noleggio: nessuna consegna richiesta
		verify(rentalService).createFromOrderItem(any(OrderItem.class), any());
	}

	/* ===================== updateStatus ===================== */

	private Order order(OrderStatus status, DeliveryMethod dm) {
		Order o = new Order();
		o.setId(500L);
		o.setUser(user(1L, UserStatus.ACTIVE));
		o.setStatus(status);
		o.setDeliveryMethod(dm);
		o.setCreatedAt(Instant.now());
		o.setTotalAmount(BigDecimal.TEN);
		o.setCardLast4("1111");
		return o;
	}

	@Test
	void updateStatus_shipped_ok() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.PAID, DeliveryMethod.SHIPPING)));
		assertEquals(OrderStatus.SHIPPED, impl.updateStatus(500L, OrderStatus.SHIPPED).getStatus());
	}

	@Test
	void updateStatus_shipped_invalidWhenPickup() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.PAID, DeliveryMethod.STORE_PICKUP)));
		assertEquals("order_invalid_status_transition",
				expect(() -> impl.updateStatus(500L, OrderStatus.SHIPPED)).getCode());
	}

	@Test
	void updateStatus_delivered_ok() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.SHIPPED, DeliveryMethod.SHIPPING)));
		assertEquals(OrderStatus.DELIVERED, impl.updateStatus(500L, OrderStatus.DELIVERED).getStatus());
	}

	@Test
	void updateStatus_pickedUp_ok() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.PAID, DeliveryMethod.STORE_PICKUP)));
		assertEquals(OrderStatus.PICKED_UP, impl.updateStatus(500L, OrderStatus.PICKED_UP).getStatus());
	}

	@Test
	void updateStatus_completed_fromDelivered_ok() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.DELIVERED, DeliveryMethod.SHIPPING)));
		assertEquals(OrderStatus.COMPLETED, impl.updateStatus(500L, OrderStatus.COMPLETED).getStatus());
	}

	@Test
	void updateStatus_completed_fromPaidDigital_ok() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.PAID, null)));
		assertEquals(OrderStatus.COMPLETED, impl.updateStatus(500L, OrderStatus.COMPLETED).getStatus());
	}

	@Test
	void updateStatus_completed_invalid() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.PAID, DeliveryMethod.SHIPPING)));
		assertEquals("order_invalid_status_transition",
				expect(() -> impl.updateStatus(500L, OrderStatus.COMPLETED)).getCode());
	}

	@Test
	void updateStatus_toPaid_invalid() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.PAID, DeliveryMethod.SHIPPING)));
		assertEquals("order_invalid_status_transition",
				expect(() -> impl.updateStatus(500L, OrderStatus.PAID)).getCode());
	}

	@Test
	void updateStatus_notFound_404() {
		when(orderRepo.findById(500L)).thenReturn(Optional.empty());
		assertEquals("order_not_found", expect(() -> impl.updateStatus(500L, OrderStatus.SHIPPED)).getCode());
	}

	/* ===================== cancel ===================== */

	@Test
	void cancel_notPaid_conflict() {
		when(orderRepo.findById(500L)).thenReturn(Optional.of(order(OrderStatus.SHIPPED, DeliveryMethod.SHIPPING)));
		assertEquals("order_cancel_only_paid",
				expect(() -> impl.updateStatus(500L, OrderStatus.CANCELLED)).getCode());
	}

	@Test
	void cancel_physicalPurchase_restoresCopies() {
		Order o = order(OrderStatus.PAID, DeliveryMethod.SHIPPING);
		OrderItem it = new OrderItem();
		it.setId(1L);
		it.setBook(book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED));
		it.setType(ItemType.PURCHASE);
		it.setQuantity(2);
		it.setUnitPrice(new BigDecimal("20.00"));
		o.addItem(it);
		when(orderRepo.findById(500L)).thenReturn(Optional.of(o));

		assertEquals(OrderStatus.CANCELLED, impl.updateStatus(500L, OrderStatus.CANCELLED).getStatus());
		verify(bookRepo).increaseAvailableCopies(10L, 2);
	}

	@Test
	void cancel_rental_terminatesLinkedRental() {
		Order o = order(OrderStatus.PAID, null);
		OrderItem it = new OrderItem();
		it.setId(7L);
		it.setBook(book(10L, BookFormat.PHYSICAL, BooksStatus.APPROVED));
		it.setType(ItemType.RENTAL);
		it.setQuantity(1);
		it.setUnitPrice(new BigDecimal("5.00"));
		o.addItem(it);
		when(orderRepo.findById(500L)).thenReturn(Optional.of(o));
		Rental r = new Rental();
		r.setId(77L);
		r.setStatus(RentalStatus.RESERVED);
		when(rentalRepo.findByOrderItemId(7L)).thenReturn(Optional.of(r));

		impl.updateStatus(500L, OrderStatus.CANCELLED);
		verify(rentalService).terminate(77L);
		verify(bookRepo, never()).increaseAvailableCopies(anyLong(), anyInt()); // niente copie per i noleggi
	}

	/* ===================== letture ===================== */

	@Test
	void listByUser_userNotFound_404() {
		when(userRepo.existsById(1L)).thenReturn(false);
		assertEquals("user_not_found", expect(() -> impl.listByUser(1L)).getCode());
	}

	@Test
	void listByUser_success() {
		when(userRepo.existsById(1L)).thenReturn(true);
		when(orderRepo.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(order(OrderStatus.PAID, null)));
		assertEquals(1, impl.listByUser(1L).size());
	}

	@Test
	void getByIdForUser_notOwned_404() {
		Order o = order(OrderStatus.PAID, null); // utente 1
		when(orderRepo.findById(500L)).thenReturn(Optional.of(o));
		assertEquals("order_not_found", expect(() -> impl.getByIdForUser(500L, 999L)).getCode());
	}

	@Test
	void listAll_withAndWithoutStatus() {
		when(orderRepo.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(order(OrderStatus.PAID, null)));
		when(orderRepo.findByStatusOrderByCreatedAtAsc(OrderStatus.PAID))
				.thenReturn(List.of(order(OrderStatus.PAID, null), order(OrderStatus.PAID, null)));
		assertEquals(1, impl.listAll(null).size());
		assertEquals(2, impl.listAll(OrderStatus.PAID).size());
	}

	@Test
	void getById_notFound_404() {
		when(orderRepo.findById(500L)).thenReturn(Optional.empty());
		assertEquals("order_not_found", expect(() -> impl.getById(500L)).getCode());
	}
}
