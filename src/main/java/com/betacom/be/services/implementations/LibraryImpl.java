package com.betacom.be.services.implementations;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.output.LibraryItemDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.mapper.LibraryMap;
import com.betacom.be.models.Book;
import com.betacom.be.models.OrderItem;
import com.betacom.be.models.Rental;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.services.interfaces.ILibraryServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** "La mia libreria": unisce gli acquisti e i noleggi in corso di un utente. */
@Slf4j
@RequiredArgsConstructor
@Service
public class LibraryImpl implements ILibraryServices {

	/** Noleggi da mostrare: quelli in corso piu' l'eventuale rinnovo in coda (RB-RENT-1). */
	private static final List<RentalStatus> VISIBLE_RENTALS = List.of(
			RentalStatus.RESERVED,
			RentalStatus.ACTIVE,
			RentalStatus.OVERDUE,
			RentalStatus.SCHEDULED);

	private final IOrderItemRepository orderItemRep;
	private final IRentalRepository rentalRep;

	// stesso parametro usato da CartImpl e RentalImpl
	@Value("${rental.renewal-window-days:5}")
	private int renewalWindowDays;

	@Transactional(readOnly = true)
	@Override
	public List<LibraryItemDTO> listByUser(Long userId) {
		log.debug("listByUser userId={}", userId);

		// Una sola voce per libro, anche se e' stato sia comprato sia noleggiato:
		// la chiave della mappa e' l'id del libro.
		Map<Long, LibraryItemDTO> items = new HashMap<>();

		// Un libro ritirato resta in libreria (RB-BOOK-7), quindi non si guarda il suo stato.
		for (OrderItem oi : orderItemRep.findByOrderUserIdAndTypeAndOrderStatusNotOrderByIdAsc(
				userId, ItemType.PURCHASE, OrderStatus.CANCELLED)) {
			addPurchase(itemOf(items, oi.getBook()), oi);
		}
		for (Rental r : rentalRep.findByUserIdAndStatusInOrderByIdAsc(userId, VISIBLE_RENTALS)) {
			addRental(itemOf(items, r.getBook()), r);
		}

		return items.values().stream()
				.sorted(Comparator.comparing(LibraryItemDTO::getTitle, String.CASE_INSENSITIVE_ORDER)
						.thenComparing(LibraryItemDTO::getBookId))
				.toList();
	}

	// ===================== metodi di supporto =====================

	/** La voce di quel libro: se non c'e' ancora la crea. */
	private LibraryItemDTO itemOf(Map<Long, LibraryItemDTO> items, Book book) {
		return items.computeIfAbsent(book.getId(), id -> LibraryMap.buildLibraryItemDTO(book));
	}

	private void addPurchase(LibraryItemDTO item, OrderItem oi) {
		// un libro fisico si puo' comprare piu' volte: teniamo la data del primo acquisto
		if (item.isPurchased()) {
			return;
		}
		item.setPurchased(true);
		item.setPurchasedAt(oi.getOrder().getCreatedAt());
		item.setCanRead(hasDigitalFile(oi.getBook()));
		item.setCanDownload(hasDigitalFile(oi.getBook()));
	}

	private void addRental(LibraryItemDTO item, Rental r) {
		// Rinnovo in coda: ha un id piu' alto del noleggio che rinnova, quindi arriva dopo.
		if (r.getStatus() == RentalStatus.SCHEDULED) {
			item.setRenewalDueAt(r.getDueAt());
			item.setRenewable(false);
			return;
		}

		item.setRentalId(r.getId());
		item.setRentalStatus(r.getStatus());
		item.setDueAt(r.getDueAt()); // null se il fisico non e' ancora stato ritirato

		if (isActiveNow(r)) {
			// "||": se il libro e' anche acquistato resta leggibile
			item.setCanRead(item.isCanRead() || hasDigitalFile(r.getBook()));
			item.setRenewable(isRenewable(r));
		}
	}

	/** Stessa regola di FileController: il job che chiude i noleggi scaduti gira una volta all'ora. */
	private boolean isActiveNow(Rental r) {
		return r.getStatus() == RentalStatus.ACTIVE
				&& (r.getDueAt() == null || !r.getDueAt().isBefore(Instant.now()));
	}

	/** RF-RENT-8: negli ultimi giorni del noleggio e solo se il libro e' ancora in catalogo. */
	private boolean isRenewable(Rental r) {
		return r.getDueAt() != null
				&& r.getBook().getStatus() == BooksStatus.APPROVED
				&& !Instant.now().isBefore(r.getDueAt().minus(renewalWindowDays, ChronoUnit.DAYS));
	}

	private boolean hasDigitalFile(Book book) {
		return book.getFormat() != BookFormat.PHYSICAL && book.getFilePath() != null;
	}
}
