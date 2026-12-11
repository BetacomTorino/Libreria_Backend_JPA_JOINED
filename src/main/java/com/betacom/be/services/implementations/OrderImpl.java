package com.betacom.be.services.implementations;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.CheckoutReq;
import com.betacom.be.DTO.output.OrderDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.DeliveryMethod;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.mapper.OrderMap;
import com.betacom.be.models.Address;
import com.betacom.be.models.Book;
import com.betacom.be.models.CartItem;
import com.betacom.be.models.Order;
import com.betacom.be.models.OrderItem;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IOrderRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IOrderServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderImpl implements IOrderServices {

	private final IOrderRepository orderRepo;
	private final IOrderItemRepository orderItemRepo;
	private final ICartItemRepository cartRepo;
	private final IBookRepository bookRepo;
	private final IUserRepository userRepo;

	/* ===================== UTENTE ===================== */

	@Override
	@Transactional(rollbackFor = Exception.class)
	public OrderDTO checkout(Long userId, CheckoutReq req) throws Exception {
		log.debug("checkout utente {}: {}", userId, req);

		User user = userRepo.findById(userId)
				.orElseThrow(() -> new Exception("Utente non trovato"));
		if (user.getStatus() != UserStatus.ACTIVE)
			throw new Exception("Utente non attivo");

		List<CartItem> cart = cartRepo.findByUser_IdOrderByCreatedAtAsc(userId);
		if (cart.isEmpty())
			throw new Exception("Il carrello e' vuoto");   // un ordine ha almeno una riga

		Order order = new Order();
		order.setUser(user);
		order.setCreatedAt(Instant.now());
		order.setStatus(OrderStatus.PAID);

		BigDecimal total = BigDecimal.ZERO;
		boolean hasPhysicalPurchase = false;

		for (CartItem ci : cart) {
			Book book = ci.getBook();
			int qty = ci.getQuantity();

			// V17: nuove righe solo per libri APPROVED
			if (book.getStatus() != BooksStatus.APPROVED)
				throw new Exception("Il libro '" + book.getTitle() + "' non e' piu' disponibile");

			// V6: un autore non compra ne' noleggia i propri libri
			if (isAuthorOf(user, book))
				throw new Exception("Non puoi acquistare o noleggiare un tuo libro: '" + book.getTitle() + "'");

			boolean digital = book.getFormat() != BookFormat.PHYSICAL;

			if (ci.getType() == ItemType.PURCHASE && digital) {
				if (qty != 1)
					throw new Exception("Di un ebook/audiolibro si acquista una sola copia: '" + book.getTitle() + "'");
				// V11: un ebook/audiolibro non si riacquista
				if (orderItemRepo.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
						userId, book.getId(), ItemType.PURCHASE, OrderStatus.CANCELLED))
					throw new Exception("Hai gia' acquistato '" + book.getTitle() + "'");
			}

			// copie fisiche (acquisto o noleggio): aggiornamento condizionato, §5.7
			if (!digital && bookRepo.decreaseAvailableCopies(book.getId(), qty) == 0)
				throw new Exception("Copie insufficienti per '" + book.getTitle() + "'");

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

			total = total.add(unitPrice.multiply(BigDecimal.valueOf(qty)));
		}

		order.setTotalAmount(total);
		order.setCardLast4(req.getCardNumber().substring(req.getCardNumber().length() - 4));
		applyDelivery(order, req, user, hasPhysicalPurchase);

		orderRepo.save(order);

		// TODO (area noleggi): per ogni riga RENTAL creare il Rental collegato all'OrderItem
		// e gestire i rinnovi (CartItem.renewalOfRental), es. rentalService.createFromOrder(order)

		cartRepo.deleteAll(cart);

		log.debug("creato ordine {} per utente {}, totale {}", order.getId(), userId, total);
		return OrderMap.toDTO(order);
	}

	@Override
	@Transactional(readOnly = true)
	public List<OrderDTO> listByUser(Long userId) throws Exception {
		if (!userRepo.existsById(userId))
			throw new Exception("Utente non trovato");
		return OrderMap.toDTOList(orderRepo.findByUserIdOrderByCreatedAtDesc(userId));
	}

	@Override
	@Transactional(readOnly = true)
	public OrderDTO getByIdForUser(Long orderId, Long userId) throws Exception {
		return OrderMap.toDTO(findOwnedOrder(orderId, userId));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public OrderDTO cancelByUser(Long orderId, Long userId) throws Exception {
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
	public OrderDTO getById(Long orderId) throws Exception {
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
	@Transactional(rollbackFor = Exception.class)
	public OrderDTO updateStatus(Long orderId, OrderStatus newStatus) throws Exception {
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

	private Order findOrder(Long orderId) throws Exception {
		return orderRepo.findById(orderId)
				.orElseThrow(() -> new Exception("Ordine non trovato"));
	}

	/** L'ordine di un altro utente risulta "non trovato", per non rivelarne l'esistenza. */
	private Order findOwnedOrder(Long orderId, Long userId) throws Exception {
		Order order = findOrder(orderId);
		if (!order.getUser().getId().equals(userId))
			throw new Exception("Ordine non trovato");
		return order;
	}

	/** Annulla un ordine PAID e restituisce le copie fisiche al magazzino. */
	private void cancel(Order order) throws Exception {
		if (order.getStatus() != OrderStatus.PAID)
			throw new Exception("Si possono annullare solo ordini in stato PAID");

		for (OrderItem item : order.getItems()) {
			if (item.getBook().getFormat() == BookFormat.PHYSICAL)
				bookRepo.increaseAvailableCopies(item.getBook().getId(), item.getQuantity());
		}
		// TODO (area noleggi): annullare i Rental nati dalle righe RENTAL di questo ordine

		order.setStatus(OrderStatus.CANCELLED);
		log.debug("ordine {} annullato", order.getId());
	}

	/**
	 * V9: il metodo di consegna serve solo se ci sono acquisti fisici.
	 * Con SHIPPING l'indirizzo e' quello della richiesta o, se manca, quello del profilo.
	 */
	private void applyDelivery(Order order, CheckoutReq req, User user, boolean hasPhysicalPurchase)
			throws Exception {
		if (!hasPhysicalPurchase) {
			order.setDeliveryMethod(null);
			order.setShippingAddress(null);
			return;
		}
		if (req.getDeliveryMethod() == null)
			throw new Exception("Scegli il metodo di consegna (SHIPPING o STORE_PICKUP)");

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
			throw new Exception("Indirizzo di spedizione incompleto");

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

	private Exception invalidTransition(OrderStatus from, OrderStatus to) {
		return new Exception("Cambio di stato non ammesso: " + from + " -> " + to);
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}