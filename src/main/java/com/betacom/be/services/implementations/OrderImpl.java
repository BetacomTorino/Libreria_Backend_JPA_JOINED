package com.betacom.be.services.implementations;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.CheckoutReq;
import com.betacom.be.DTO.output.OrderDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.DeliveryMethod;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.OrderMap;
import com.betacom.be.models.Address;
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
import com.betacom.be.services.interfaces.IOrderServices;
import com.betacom.be.services.interfaces.IRentalServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderImpl implements IOrderServices {

	private static final Set<RentalStatus> CANCELLABLE_RENTALS = Set.of(
			RentalStatus.RESERVED,
			RentalStatus.SCHEDULED,
			RentalStatus.ACTIVE,
			RentalStatus.OVERDUE
	);

	private final IOrderRepository orderRepo;
	private final IOrderItemRepository orderItemRepo;
	private final ICartItemRepository cartRepo;
	private final IBookRepository bookRepo;
	private final IUserRepository userRepo;
	private final IRentalRepository rentalRepo;
	private final IRentalServices rentalService;

	private record PendingRental(OrderItem item, Long previousRentalId) {}

	/* ===================== UTENTE ===================== */

	@Override
	@Transactional
	public OrderDTO checkout(Long userId, CheckoutReq req) {
		log.debug("checkout utente {}: {}", userId, req);

		User user = userRepo.findById(userId)
				.orElseThrow(() -> LibreriaException.notFound("user_not_found"));
		if (user.getStatus() != UserStatus.ACTIVE)
			throw LibreriaException.forbidden("user_not_active");

		List<CartItem> cart = cartRepo.findByUserIdOrderByCreatedAtAsc(userId);
		if (cart.isEmpty())
			throw new LibreriaException("order_cart_empty");   // un ordine ha almeno una riga

		Order order = new Order();
		order.setUser(user);
		order.setCreatedAt(Instant.now());
		order.setStatus(OrderStatus.PAID);

		BigDecimal total = BigDecimal.ZERO;
		boolean hasPhysicalPurchase = false;
		List<PendingRental> pendingRentals = new ArrayList<>();

		for (CartItem ci : cart) {
			Book book = ci.getBook();
			int qty = ci.getQuantity();
			boolean isRenewal = ci.getRenewalOfRental() != null;

			// V17: nuove righe solo per libri APPROVED
			if (book.getStatus() != BooksStatus.APPROVED)
				throw LibreriaException.conflict("order_book_not_available");

			// V6: un autore non compra ne' noleggia i propri libri
			if (isAuthorOf(user, book))
				throw LibreriaException.forbidden("order_own_book_not_allowed");

			boolean digital = book.getFormat() != BookFormat.PHYSICAL;

			if (ci.getType() == ItemType.PURCHASE && digital) {
				if (qty != 1)
					throw new LibreriaException("order_digital_single_copy");
				// V11: un ebook/audiolibro non si riacquista
				if (orderItemRepo.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
						userId, book.getId(), ItemType.PURCHASE, OrderStatus.CANCELLED))
					throw LibreriaException.conflict("order_digital_already_purchased");
			}

			// Copie fisiche (acquisto o nuovo noleggio): il rinnovo non scala una seconda copia
			if (!digital && !isRenewal && bookRepo.decreaseAvailableCopies(book.getId(), qty) == 0)
				throw LibreriaException.conflict("order_insufficient_copies");

			if (ci.getType() == ItemType.PURCHASE && !digital)
				hasPhysicalPurchase = true;

			BigDecimal unitPrice = ci.getType() == ItemType.PURCHASE
					? book.getPurchasePrice()
					: book.getRentalPrice();

			OrderItem item = new OrderItem();
			item.setBook(book);
			item.setType(ci.getType());
			item.setQuantity(qty);
			item.setUnitPrice(unitPrice);
			order.addItem(item);

			if (ci.getType() == ItemType.RENTAL) {
				Long previousRentalId = isRenewal ? ci.getRenewalOfRental().getId() : null;
				pendingRentals.add(new PendingRental(item, previousRentalId));
			}

			total = total.add(unitPrice.multiply(BigDecimal.valueOf(qty)));
		}

		order.setTotalAmount(total);
		order.setCardLast4(req.getCardNumber().substring(req.getCardNumber().length() - 4));
		applyDelivery(order, req, user, hasPhysicalPurchase);

		// saveAndFlush assegna gli ID a Order e OrderItem prima di creare i Rental collegati
		orderRepo.saveAndFlush(order);

		// Crea i Rental (nuovi o rinnovi) per ogni riga RENTAL dell'ordine
		for (PendingRental pr : pendingRentals) {
			try {
				rentalService.createFromOrderItem(pr.item(), pr.previousRentalId());
			} catch (LibreriaException e) {
				throw e;
			} catch (Exception e) {
				log.warn("Errore creazione noleggio per orderItem {}: {}", pr.item().getId(), e.getMessage());
				throw LibreriaException.conflict("order_rental_creation_failed");
			}
		}

		cartRepo.deleteAll(cart);

		log.debug("creato ordine {} per utente {}, totale {}", order.getId(), userId, total);
		return OrderMap.toDTO(order);
	}

	@Override
	@Transactional(readOnly = true)
	public List<OrderDTO> listByUser(Long userId) {
		if (!userRepo.existsById(userId))
			throw LibreriaException.notFound("user_not_found");
		return OrderMap.toDTOList(orderRepo.findByUserIdOrderByCreatedAtDesc(userId));
	}

	@Override
	@Transactional(readOnly = true)
	public OrderDTO getByIdForUser(Long orderId, Long userId) {
		return OrderMap.toDTO(findOwnedOrder(orderId, userId));
	}

	@Override
	@Transactional
	public OrderDTO cancelByUser(Long orderId, Long userId) {
		Order order = findOwnedOrder(orderId, userId);
		cancel(order);
		return OrderMap.toDTO(order);
	}

	/* ===================== ADMIN ===================== */

	@Override
	@Transactional(readOnly = true)
	public List<OrderDTO> listAll(OrderStatus status) {
		List<Order> orders = status == null
				? orderRepo.findAllByOrderByCreatedAtDesc()
				: orderRepo.findByStatusOrderByCreatedAtAsc(status);
		return OrderMap.toDTOList(orders);
	}

	@Override
	@Transactional(readOnly = true)
	public OrderDTO getById(Long orderId) {
		return OrderMap.toDTO(findOrder(orderId));
	}

	/**
	 * Transizioni ammesse:
	 * PAID -> SHIPPED -> DELIVERED -> COMPLETED   (spedizione)
	 * PAID -> PICKED_UP -> COMPLETED              (ritiro in negozio)
	 * PAID -> COMPLETED                           (solo digitali/noleggi, nessuna consegna)
	 * PAID -> CANCELLED
	 */
	@Override
	@Transactional
	public OrderDTO updateStatus(Long orderId, OrderStatus newStatus) {
		Order order = findOrder(orderId);
		OrderStatus current = order.getStatus();
		DeliveryMethod dm = order.getDeliveryMethod();
		Instant now = Instant.now();

		switch (newStatus) {
		case SHIPPED -> {
			if (current != OrderStatus.PAID || dm != DeliveryMethod.SHIPPING)
				throw invalidTransition(current, newStatus);
			order.setShippedAt(now);
		}
		case DELIVERED -> {
			if (current != OrderStatus.SHIPPED)
				throw invalidTransition(current, newStatus);
			order.setDeliveredAt(now);
		}
		case PICKED_UP -> {
			if (current != OrderStatus.PAID || dm != DeliveryMethod.STORE_PICKUP)
				throw invalidTransition(current, newStatus);
			order.setPickedUpAt(now);
		}
		case COMPLETED -> {
			boolean ok = current == OrderStatus.DELIVERED
					|| current == OrderStatus.PICKED_UP
					|| (current == OrderStatus.PAID && dm == null);
			if (!ok)
				throw invalidTransition(current, newStatus);
		}
		case CANCELLED -> {
			cancel(order);
			return OrderMap.toDTO(order);
		}
		default -> throw invalidTransition(current, newStatus);
		}

		order.setStatus(newStatus);
		log.debug("ordine {}: {} -> {}", orderId, current, newStatus);
		return OrderMap.toDTO(order);
	}

	/* ===================== METODI DI SUPPORTO ===================== */

	private Order findOrder(Long orderId) {
		return orderRepo.findById(orderId)
				.orElseThrow(() -> LibreriaException.notFound("order_not_found"));
	}

	/** L'ordine di un altro utente risulta "non trovato", per non rivelarne l'esistenza. */
	private Order findOwnedOrder(Long orderId, Long userId) {
		Order order = findOrder(orderId);
		if (!order.getUser().getId().equals(userId))
			throw LibreriaException.notFound("order_not_found");
		return order;
	}

	/**
	 * Annulla un ordine PAID:
	 * - per gli acquisti fisici (PURCHASE) restituisce le copie al magazzino;
	 * - per i noleggi (RENTAL) termina il Rental collegato (che rilascia la copia solo se non era SCHEDULED).
	 */
	private void cancel(Order order) {
		if (order.getStatus() != OrderStatus.PAID)
			throw LibreriaException.conflict("order_cancel_only_paid");

		for (OrderItem item : order.getItems()) {
			if (item.getType() == ItemType.PURCHASE && item.getBook().getFormat() == BookFormat.PHYSICAL) {
				bookRepo.increaseAvailableCopies(item.getBook().getId(), item.getQuantity());
			} else if (item.getType() == ItemType.RENTAL) {
				cancelLinkedRental(item);
			}
		}

		order.setStatus(OrderStatus.CANCELLED);
		log.debug("ordine {} annullato", order.getId());
	}

	private void cancelLinkedRental(OrderItem item) {
		Rental rental = rentalRepo.findByOrderItemId(item.getId()).orElse(null);
		if (rental == null || !CANCELLABLE_RENTALS.contains(rental.getStatus())) {
			return;
		}
		try {
			rentalService.terminate(rental.getId());
		} catch (LibreriaException e) {
			throw e;
		} catch (Exception e) {
			log.warn("Errore terminazione noleggio {} su annullamento ordine: {}", rental.getId(), e.getMessage());
			throw LibreriaException.conflict("order_rental_cancel_failed");
		}
	}

	/**
	 * V9: il metodo di consegna serve solo se ci sono acquisti fisici.
	 * Con SHIPPING l'indirizzo e' quello della richiesta o, se manca, quello del profilo.
	 */
	private void applyDelivery(Order order, CheckoutReq req, User user, boolean hasPhysicalPurchase) {
		if (!hasPhysicalPurchase) {
			order.setDeliveryMethod(null);
			order.setShippingAddress(null);
			return;
		}
		if (req.getDeliveryMethod() == null)
			throw new LibreriaException("order_delivery_method_required");

		order.setDeliveryMethod(req.getDeliveryMethod());

		if (req.getDeliveryMethod() == DeliveryMethod.STORE_PICKUP) {
			order.setShippingAddress(null);
			return;
		}

		Address address = hasAnyShippingField(req)
				? new Address(req.getShippingStreet(), req.getShippingCity(),
						req.getShippingZipCode(), req.getShippingProvince())
				: copyOf(user.getAddress());

		if (address == null || isBlank(address.getStreet()) || isBlank(address.getCity())
				|| isBlank(address.getZipCode()) || isBlank(address.getProvince()))
			throw new LibreriaException("order_shipping_address_incomplete");

		address.setProvince(address.getProvince().toUpperCase());
		order.setShippingAddress(address);
	}

	/** Copia (non riferimento): se l'utente cambia indirizzo, l'ordine non cambia (§1.3). */
	private Address copyOf(Address a) {
		return a == null ? null : new Address(a.getStreet(), a.getCity(), a.getZipCode(), a.getProvince());
	}

	private boolean hasAnyShippingField(CheckoutReq req) {
		return !isBlank(req.getShippingStreet()) || !isBlank(req.getShippingCity())
				|| !isBlank(req.getShippingZipCode()) || !isBlank(req.getShippingProvince());
	}

	private boolean isAuthorOf(User user, Book book) {
		return book.getAuthors().stream()
				.anyMatch(a -> a.getUser() != null && a.getUser().getId().equals(user.getId()));
	}

	private LibreriaException invalidTransition(OrderStatus from, OrderStatus to) {
		log.debug("Cambio di stato ordine non ammesso: {} -> {}", from, to);
		return LibreriaException.conflict("order_invalid_status_transition");
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}