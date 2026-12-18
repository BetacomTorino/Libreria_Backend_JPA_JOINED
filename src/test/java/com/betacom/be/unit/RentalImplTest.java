package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Book;
import com.betacom.be.models.Order;
import com.betacom.be.models.OrderItem;
import com.betacom.be.models.Rental;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.services.implementations.RentalImpl;

/** Unit test di RentalImpl (Mockito sul repository, nessun contesto Spring). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RentalImplTest {

	@Mock private IRentalRepository rentalR;
	@InjectMocks private RentalImpl impl;

	@BeforeEach
	void cfg() {
		ReflectionTestUtils.setField(impl, "durationDays", 30);
		ReflectionTestUtils.setField(impl, "renewalWindowDays", 5);
		ReflectionTestUtils.setField(impl, "pickupDeadlineDays", 7);
		ReflectionTestUtils.setField(impl, "penaltyPerDay", new BigDecimal("0.50"));
		// save: assegna un id se mancante e restituisce l'entita'
		when(rentalR.save(any(Rental.class))).thenAnswer(i -> {
			Rental r = i.getArgument(0);
			if (r.getId() == null) r.setId(123L);
			return r;
		});
	}

	/* ---------- helper ---------- */

	private User user(long id) {
		User u = new User();
		u.setId(id);
		u.setUsername("user" + id);
		return u;
	}

	private Book book(long id, BookFormat format, Integer copies) {
		Book b = new Book();
		b.setId(id);
		b.setTitle("Libro " + id);
		b.setFormat(format);
		b.setAvailableCopies(copies);
		return b;
	}

	private OrderItem orderItem(long id, User u, Book b, ItemType type) {
		Order o = new Order();
		o.setId(1L);
		o.setUser(u);
		OrderItem it = new OrderItem();
		it.setId(id);
		it.setOrder(o);
		it.setBook(b);
		it.setType(type);
		return it;
	}

	private Rental rental(long id, User u, Book b, RentalStatus status) {
		Rental r = new Rental();
		r.setId(id);
		r.setUser(u);
		r.setBook(b);
		r.setOrderItem(orderItem(900 + id, u, b, ItemType.RENTAL));
		r.setStatus(status);
		return r;
	}

	private void assertLibreria(Executable e, String code, HttpStatus status) {
		LibreriaException ex = assertThrows(LibreriaException.class, e);
		assertEquals(code, ex.getCode());
		assertEquals(status, ex.getStatus());
	}

	private interface Executable extends org.junit.jupiter.api.function.Executable {}

	/* ===================== createFromOrderItem ===================== */

	@Test
	void create_notRentalItem_throws() {
		OrderItem it = orderItem(1L, user(1L), book(1L, BookFormat.PHYSICAL, 2), ItemType.PURCHASE);
		assertLibreria(() -> impl.createFromOrderItem(it, null),
				"rental_order_item_not_rental", HttpStatus.BAD_REQUEST);
	}

	@Test
	void create_alreadyExistsForOrderItem_conflict() {
		OrderItem it = orderItem(1L, user(1L), book(1L, BookFormat.PHYSICAL, 2), ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(true);
		assertLibreria(() -> impl.createFromOrderItem(it, null),
				"rental_already_exists_for_order_item", HttpStatus.CONFLICT);
	}

	@Test
	void create_newPhysical_isReserved() {
		OrderItem it = orderItem(1L, user(1L), book(5L, BookFormat.PHYSICAL, 2), ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(false);
		when(rentalR.existsByUserIdAndBookIdAndStatusIn(anyLong(), anyLong(), any())).thenReturn(false);

		Long id = impl.createFromOrderItem(it, null);

		ArgumentCaptor<Rental> cap = ArgumentCaptor.forClass(Rental.class);
		org.mockito.Mockito.verify(rentalR).save(cap.capture());
		assertEquals(123L, id);
		assertEquals(RentalStatus.RESERVED, cap.getValue().getStatus());
	}

	@Test
	void create_newDigital_isActiveWithDueDate() {
		OrderItem it = orderItem(1L, user(1L), book(5L, BookFormat.EBOOK, null), ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(false);
		when(rentalR.existsByUserIdAndBookIdAndStatusIn(anyLong(), anyLong(), any())).thenReturn(false);

		ArgumentCaptor<Rental> cap = ArgumentCaptor.forClass(Rental.class);
		impl.createFromOrderItem(it, null);
		org.mockito.Mockito.verify(rentalR).save(cap.capture());

		Rental saved = cap.getValue();
		assertEquals(RentalStatus.ACTIVE, saved.getStatus());
		assertNotNull(saved.getStartAt());
		assertNotNull(saved.getDueAt());
	}

	@Test
	void create_newPhysical_alreadyInProgress_conflict() {
		OrderItem it = orderItem(1L, user(1L), book(5L, BookFormat.PHYSICAL, 2), ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(false);
		when(rentalR.existsByUserIdAndBookIdAndStatusIn(anyLong(), anyLong(), any())).thenReturn(true);
		assertLibreria(() -> impl.createFromOrderItem(it, null),
				"rental_already_in_progress", HttpStatus.CONFLICT);
	}

	@Test
	void create_renewal_mismatch_throws() {
		User u = user(1L);
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		OrderItem it = orderItem(1L, u, b, ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(false);
		// precedente di un ALTRO libro -> mismatch
		Rental prev = rental(50L, u, book(999L, BookFormat.PHYSICAL, 1), RentalStatus.ACTIVE);
		when(rentalR.findById(50L)).thenReturn(Optional.of(prev));
		assertLibreria(() -> impl.createFromOrderItem(it, 50L),
				"rental_renewal_mismatch", HttpStatus.BAD_REQUEST);
	}

	@Test
	void create_renewal_prevNotActive_conflict() {
		User u = user(1L);
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		OrderItem it = orderItem(1L, u, b, ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(false);
		Rental prev = rental(50L, u, b, RentalStatus.RESERVED);
		when(rentalR.findById(50L)).thenReturn(Optional.of(prev));
		assertLibreria(() -> impl.createFromOrderItem(it, 50L),
				"rental_renewal_not_active", HttpStatus.CONFLICT);
	}

	@Test
	void create_renewal_tooEarly_conflict() {
		User u = user(1L);
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		OrderItem it = orderItem(1L, u, b, ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(false);
		Rental prev = rental(50L, u, b, RentalStatus.ACTIVE);
		prev.setDueAt(Instant.now().plus(30, ChronoUnit.DAYS)); // finestra non ancora aperta
		when(rentalR.findById(50L)).thenReturn(Optional.of(prev));
		assertLibreria(() -> impl.createFromOrderItem(it, 50L),
				"rental_renewal_too_early", HttpStatus.CONFLICT);
	}

	@Test
	void create_renewal_alreadyRenewed_conflict() {
		User u = user(1L);
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		OrderItem it = orderItem(1L, u, b, ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(false);
		Rental prev = rental(50L, u, b, RentalStatus.ACTIVE);
		prev.setDueAt(Instant.now().plus(2, ChronoUnit.DAYS)); // dentro la finestra
		when(rentalR.findById(50L)).thenReturn(Optional.of(prev));
		when(rentalR.findByPreviousRentalId(50L)).thenReturn(Optional.of(rental(60L, u, b, RentalStatus.SCHEDULED)));
		assertLibreria(() -> impl.createFromOrderItem(it, 50L),
				"rental_already_renewed", HttpStatus.CONFLICT);
	}

	@Test
	void create_renewal_success_isScheduled() {
		User u = user(1L);
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		OrderItem it = orderItem(1L, u, b, ItemType.RENTAL);
		when(rentalR.existsByOrderItemId(1L)).thenReturn(false);
		Rental prev = rental(50L, u, b, RentalStatus.ACTIVE);
		Instant prevDue = Instant.now().plus(2, ChronoUnit.DAYS);
		prev.setDueAt(prevDue);
		when(rentalR.findById(50L)).thenReturn(Optional.of(prev));
		when(rentalR.findByPreviousRentalId(50L)).thenReturn(Optional.empty());

		ArgumentCaptor<Rental> cap = ArgumentCaptor.forClass(Rental.class);
		impl.createFromOrderItem(it, 50L);
		org.mockito.Mockito.verify(rentalR).save(cap.capture());

		Rental saved = cap.getValue();
		assertEquals(RentalStatus.SCHEDULED, saved.getStatus());
		assertEquals(prevDue, saved.getStartAt());
		assertEquals(prevDue.plus(30, ChronoUnit.DAYS), saved.getDueAt());
	}

	/* ===================== getById / getByIdForUser / list ===================== */

	@Test
	void getById_notFound() {
		when(rentalR.findById(7L)).thenReturn(Optional.empty());
		assertLibreria(() -> impl.getById(7L), "rental_not_found", HttpStatus.NOT_FOUND);
	}

	@Test
	void getById_success() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.RESERVED);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertEquals(7L, impl.getById(7L).getId());
	}

	@Test
	void getByIdForUser_notOwned_notFound() {
		when(rentalR.findByIdAndUserId(7L, 1L)).thenReturn(Optional.empty());
		assertLibreria(() -> impl.getByIdForUser(7L, 1L), "rental_not_found", HttpStatus.NOT_FOUND);
	}

	@Test
	void getByIdForUser_success() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.ACTIVE);
		when(rentalR.findByIdAndUserId(7L, 1L)).thenReturn(Optional.of(r));
		assertEquals(RentalStatus.ACTIVE, impl.getByIdForUser(7L, 1L).getStatus());
	}

	@Test
	void listByUser_mapsList() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.ACTIVE);
		when(rentalR.findByUserIdOrderByIdDesc(1L)).thenReturn(List.of(r));
		assertEquals(1, impl.listByUser(1L).size());
	}

	@Test
	void list_allFourBranches() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.ACTIVE);
		when(rentalR.findByStatusAndBookFormatOrderByIdDesc(RentalStatus.ACTIVE, BookFormat.PHYSICAL)).thenReturn(List.of(r));
		when(rentalR.findByStatusOrderByIdDesc(RentalStatus.ACTIVE)).thenReturn(List.of(r));
		when(rentalR.findByBookFormatOrderByIdDesc(BookFormat.PHYSICAL)).thenReturn(List.of(r));
		when(rentalR.findAllByOrderByIdDesc()).thenReturn(List.of(r, r));

		assertEquals(1, impl.list(RentalStatus.ACTIVE, BookFormat.PHYSICAL).size());
		assertEquals(1, impl.list(RentalStatus.ACTIVE, null).size());
		assertEquals(1, impl.list(null, BookFormat.PHYSICAL).size());
		assertEquals(2, impl.list(null, null).size());
	}

	/* ===================== pickUp ===================== */

	@Test
	void pickUp_digital_throwsPhysicalOnly() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.EBOOK, null), RentalStatus.RESERVED);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertLibreria(() -> impl.pickUp(7L), "rental_physical_only", HttpStatus.BAD_REQUEST);
	}

	@Test
	void pickUp_notReserved_conflict() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.ACTIVE);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertLibreria(() -> impl.pickUp(7L), "rental_pickup_not_reserved", HttpStatus.CONFLICT);
	}

	@Test
	void pickUp_success_becomesActive() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.RESERVED);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		impl.pickUp(7L);
		assertEquals(RentalStatus.ACTIVE, r.getStatus());
		assertNotNull(r.getPickedUpAt());
		assertNotNull(r.getDueAt());
	}

	/* ===================== returnRental ===================== */

	@Test
	void return_notActive_conflict() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.RESERVED);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertLibreria(() -> impl.returnRental(7L), "rental_return_not_active", HttpStatus.CONFLICT);
	}

	@Test
	void return_onTime_noPenalty_andReleasesCopy() {
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		Rental r = rental(7L, user(1L), b, RentalStatus.ACTIVE);
		r.setDueAt(Instant.now().plus(5, ChronoUnit.DAYS));
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		when(rentalR.findByPreviousRentalId(7L)).thenReturn(Optional.empty());

		impl.returnRental(7L);

		assertEquals(RentalStatus.RETURNED, r.getStatus());
		assertNull(r.getPenaltyAmount());
		assertEquals(3, b.getAvailableCopies()); // copia restituita
	}

	@Test
	void return_late_computesPenalty() {
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		Rental r = rental(7L, user(1L), b, RentalStatus.ACTIVE);
		r.setDueAt(Instant.now().minus(2, ChronoUnit.DAYS)); // 2 giorni di ritardo
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		when(rentalR.findByPreviousRentalId(7L)).thenReturn(Optional.empty());

		impl.returnRental(7L);

		assertEquals(RentalStatus.RETURNED, r.getStatus());
		assertNotNull(r.getPenaltyAmount());
		assertEquals(0, r.getPenaltyAmount().compareTo(new BigDecimal("1.00")));
	}

	/* ===================== payPenalty ===================== */

	@Test
	void payPenalty_noPenalty_conflict() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.RETURNED);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertLibreria(() -> impl.payPenalty(7L), "rental_no_penalty", HttpStatus.CONFLICT);
	}

	@Test
	void payPenalty_alreadyPaid_conflict() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.RETURNED);
		r.setPenaltyAmount(new BigDecimal("1.00"));
		r.setPenaltyPaidAt(Instant.now());
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertLibreria(() -> impl.payPenalty(7L), "rental_penalty_already_paid", HttpStatus.CONFLICT);
	}

	@Test
	void payPenalty_success_setsPaidAt() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.RETURNED);
		r.setPenaltyAmount(new BigDecimal("1.00"));
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		impl.payPenalty(7L);
		assertNotNull(r.getPenaltyPaidAt());
	}

	/* ===================== terminate ===================== */

	@Test
	void terminate_notInProgress_conflict() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.RETURNED);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertLibreria(() -> impl.terminate(7L), "rental_terminate_not_in_progress", HttpStatus.CONFLICT);
	}

	@Test
	void terminate_active_releasesCopy() {
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		Rental r = rental(7L, user(1L), b, RentalStatus.ACTIVE);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		when(rentalR.findByPreviousRentalId(7L)).thenReturn(Optional.empty());
		impl.terminate(7L);
		assertEquals(RentalStatus.TERMINATED, r.getStatus());
		assertEquals(3, b.getAvailableCopies());
	}

	@Test
	void terminate_scheduled_doesNotReleaseCopy() {
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		Rental r = rental(7L, user(1L), b, RentalStatus.SCHEDULED);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		when(rentalR.findByPreviousRentalId(7L)).thenReturn(Optional.empty());
		impl.terminate(7L);
		assertEquals(RentalStatus.TERMINATED, r.getStatus());
		assertEquals(2, b.getAvailableCopies()); // SCHEDULED non teneva copia
	}

	/* ===================== updateDueAt ===================== */

	@Test
	void updateDueAt_invalidStatus_conflict() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.RESERVED);
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertLibreria(() -> impl.updateDueAt(7L, Instant.now().plus(5, ChronoUnit.DAYS)),
				"rental_due_date_invalid_status", HttpStatus.CONFLICT);
	}

	@Test
	void updateDueAt_beforeStart_throws() {
		Rental r = rental(7L, user(1L), book(5L, BookFormat.PHYSICAL, 2), RentalStatus.ACTIVE);
		r.setStartAt(Instant.now());
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		assertLibreria(() -> impl.updateDueAt(7L, Instant.now().minus(1, ChronoUnit.DAYS)),
				"rental_due_date_before_start", HttpStatus.BAD_REQUEST);
	}

	@Test
	void updateDueAt_overdueBecomesActive_andReschedulesRenewal() {
		Book b = book(5L, BookFormat.PHYSICAL, 2);
		Rental r = rental(7L, user(1L), b, RentalStatus.OVERDUE);
		r.setStartAt(Instant.now().minus(40, ChronoUnit.DAYS));
		when(rentalR.findById(7L)).thenReturn(Optional.of(r));
		Rental next = rental(8L, user(1L), b, RentalStatus.SCHEDULED);
		when(rentalR.findByPreviousRentalId(7L)).thenReturn(Optional.of(next));

		Instant newDue = Instant.now().plus(10, ChronoUnit.DAYS);
		impl.updateDueAt(7L, newDue);

		assertEquals(RentalStatus.ACTIVE, r.getStatus());
		assertEquals(newDue, r.getDueAt());
		assertEquals(newDue, next.getStartAt());
		assertEquals(newDue.plus(30, ChronoUnit.DAYS), next.getDueAt());
	}

	/* ===================== job schedulati ===================== */

	@Test
	void updateExpired_handlesRenewalPhysicalAndDigital() {
		User u = user(1L);
		Rental r1 = rental(1L, u, book(10L, BookFormat.PHYSICAL, 1), RentalStatus.ACTIVE); // -> OVERDUE
		Rental r2 = rental(2L, u, book(20L, BookFormat.EBOOK, null), RentalStatus.ACTIVE);  // -> EXPIRED
		Rental r3 = rental(3L, u, book(30L, BookFormat.PHYSICAL, 1), RentalStatus.ACTIVE);  // ha rinnovo -> EXPIRED
		r3.setPickedUpAt(Instant.now().minus(40, ChronoUnit.DAYS));
		Rental next = rental(4L, u, book(30L, BookFormat.PHYSICAL, 1), RentalStatus.SCHEDULED);

		when(rentalR.findByStatusAndDueAtBefore(org.mockito.ArgumentMatchers.eq(RentalStatus.ACTIVE), any()))
				.thenReturn(List.of(r1, r2, r3));
		when(rentalR.findByPreviousRentalId(1L)).thenReturn(Optional.empty());
		when(rentalR.findByPreviousRentalId(2L)).thenReturn(Optional.empty());
		when(rentalR.findByPreviousRentalId(3L)).thenReturn(Optional.of(next));

		int n = impl.updateExpired();

		assertEquals(3, n);
		assertEquals(RentalStatus.OVERDUE, r1.getStatus());
		assertEquals(RentalStatus.EXPIRED, r2.getStatus());
		assertEquals(RentalStatus.EXPIRED, r3.getStatus());
		assertEquals(RentalStatus.ACTIVE, next.getStatus());
	}

	@Test
	void cancelUnclaimedReservations_cancelsAndReleases() {
		Book b = book(10L, BookFormat.PHYSICAL, 1);
		Rental r = rental(1L, user(1L), b, RentalStatus.RESERVED);
		when(rentalR.findByStatusAndOrderItemOrderCreatedAtBefore(org.mockito.ArgumentMatchers.eq(RentalStatus.RESERVED), any()))
				.thenReturn(List.of(r));

		int n = impl.cancelUnclaimedReservations();

		assertEquals(1, n);
		assertEquals(RentalStatus.CANCELLED, r.getStatus());
		assertEquals(2, b.getAvailableCopies()); // copia liberata
	}
}
