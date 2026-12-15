package com.betacom.be.services.implementations;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.CartItemsReq;
import com.betacom.be.DTO.output.CartItemDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.CartItemMap;
import com.betacom.be.models.Book;
import com.betacom.be.models.CartItem;
import com.betacom.be.models.Rental;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.ICartServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartImpl implements ICartServices {

	private static final List<RentalStatus> RENTALS_IN_PROGRESS = List.of(
			RentalStatus.RESERVED,
			RentalStatus.ACTIVE,
			RentalStatus.OVERDUE
	);

	private final ICartItemRepository cartRepo;
	private final IUserRepository userRepo;
	private final IBookRepository bookRepo;
	private final IOrderItemRepository orderItemRepo;
	private final IRentalRepository rentalRepo;

	@Value("${rental.renewal-window-days:5}")
	private int renewalWindowDays;

	@Override
	@Transactional(readOnly = true)
	public List<CartItemDTO> listByUser(Long userId) {
		log.debug("listByUser: {}", userId);
		if (!userRepo.existsById(userId))
			throw LibreriaException.notFound("user_not_found");
		return CartItemMap.buildCartItemDTOList(cartRepo.findByUserIdOrderByCreatedAtAsc(userId));
	}

	@Override
	@Transactional
	public CartItemDTO addItem(Long userId, CartItemsReq req) {
		log.debug("addItem utente {}: {}", userId, req);

		User user = findActiveUser(userId);
		Book book = bookRepo.findById(req.getBookId())
				.orElseThrow(() -> LibreriaException.notFound("book_not_found"));

		if (book.getStatus() != BooksStatus.APPROVED)
			throw LibreriaException.conflict("cart_book_not_available");

		if (isAuthorOf(user, book))
			throw LibreriaException.forbidden("cart_own_book_not_allowed");

		if (req.getType() == ItemType.RENTAL) {
			return addRentalItem(user, book, req);
		}
		return addPurchaseItem(user, book, req);
	}

	@Override
	@Transactional
	public CartItemDTO updateQuantity(Long userId, CartItemsReq req) {
		log.debug("updateQuantity utente {}: {}", userId, req);

		findActiveUser(userId);
		CartItem item = findOwnedCartItem(req.getId(), userId);
		int qty = req.getQuantity();

		if (item.getType() == ItemType.RENTAL) {
			if (qty != 1)
				throw new LibreriaException("cart_rental_single_copy");
			return CartItemMap.buildCartItemDTO(item);
		}

		Book book = item.getBook();
		if (book.getStatus() != BooksStatus.APPROVED)
			throw LibreriaException.conflict("cart_book_not_available");

		if (book.getFormat() != BookFormat.PHYSICAL) {
			if (qty != 1)
				throw new LibreriaException("cart_digital_single_copy");
		} else {
			checkPhysicalCopies(book, qty);
		}

		item.setQuantity(qty);
		cartRepo.save(item);
		return CartItemMap.buildCartItemDTO(item);
	}

	@Override
	@Transactional
	public void removeItem(Long userId, Long cartItemId) {
		log.debug("removeItem utente {}: {}", userId, cartItemId);

		findActiveUser(userId);
		CartItem item = findOwnedCartItem(cartItemId, userId);
		cartRepo.delete(item);
	}

	@Override
	@Transactional
	public void clearCart(Long userId) {
		log.debug("clearCart utente {}", userId);

		findActiveUser(userId);
		cartRepo.deleteByUserId(userId);
	}

	/* ===================== METODI DI SUPPORTO ===================== */

	private CartItemDTO addPurchaseItem(User user, Book book, CartItemsReq req) {
		if (req.getRenewalOfRentalId() != null)
			throw new LibreriaException("cart_renewal_only_for_rental");

		boolean digital = book.getFormat() != BookFormat.PHYSICAL;
		int qty = req.getQuantity();

		if (digital) {
			if (qty != 1)
				throw new LibreriaException("cart_digital_single_copy");

			if (orderItemRepo.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
					user.getId(), book.getId(), ItemType.PURCHASE, OrderStatus.CANCELLED))
				throw LibreriaException.conflict("cart_digital_already_purchased");

			if (cartRepo.findByUserIdAndBookIdAndType(user.getId(), book.getId(), ItemType.PURCHASE).isPresent())
				throw LibreriaException.conflict("cart_digital_already_in_cart");

			CartItem saved = createCartItem(user, book, ItemType.PURCHASE, 1, null);
			return CartItemMap.buildCartItemDTO(saved);
		}

		Optional<CartItem> existingOpt = cartRepo.findByUserIdAndBookIdAndType(
				user.getId(), book.getId(), ItemType.PURCHASE);

		if (existingOpt.isPresent()) {
			CartItem existing = existingOpt.get();
			int newQty = existing.getQuantity() + qty;
			checkPhysicalCopies(book, newQty);
			existing.setQuantity(newQty);
			cartRepo.save(existing);
			return CartItemMap.buildCartItemDTO(existing);
		}

		checkPhysicalCopies(book, qty);
		CartItem saved = createCartItem(user, book, ItemType.PURCHASE, qty, null);
		return CartItemMap.buildCartItemDTO(saved);
	}

	private CartItemDTO addRentalItem(User user, Book book, CartItemsReq req) {
		if (req.getQuantity() != 1)
			throw new LibreriaException("cart_rental_single_copy");

		if (cartRepo.findByUserIdAndBookIdAndType(user.getId(), book.getId(), ItemType.RENTAL).isPresent())
			throw LibreriaException.conflict("cart_rental_already_in_cart");

		Rental renewalOf = null;
		if (req.getRenewalOfRentalId() != null) {
			renewalOf = validateRenewal(user.getId(), book.getId(), req.getRenewalOfRentalId());
		} else {
			if (rentalRepo.existsByUserIdAndBookIdAndStatusIn(user.getId(), book.getId(), RENTALS_IN_PROGRESS))
				throw LibreriaException.conflict("cart_rental_already_in_progress");

			if (book.getFormat() == BookFormat.PHYSICAL)
				checkPhysicalCopies(book, 1);
		}

		CartItem saved = createCartItem(user, book, ItemType.RENTAL, 1, renewalOf);
		return CartItemMap.buildCartItemDTO(saved);
	}

	private Rental validateRenewal(Long userId, Long bookId, Long rentalId) {
		Rental prev = rentalRepo.findByIdAndUserId(rentalId, userId)
				.orElseThrow(() -> LibreriaException.notFound("rental_not_found"));

		if (!prev.getBook().getId().equals(bookId))
			throw new LibreriaException("cart_renewal_book_mismatch");

		if (prev.getStatus() != RentalStatus.ACTIVE)
			throw LibreriaException.conflict("cart_renewal_only_active");

		Instant windowStart = prev.getDueAt().minus(renewalWindowDays, ChronoUnit.DAYS);
		if (Instant.now().isBefore(windowStart))
			throw LibreriaException.conflict("cart_renewal_outside_window");

		if (rentalRepo.findByPreviousRentalId(prev.getId()).isPresent())
			throw LibreriaException.conflict("cart_renewal_already_done");

		if (cartRepo.existsByRenewalOfRentalId(prev.getId()))
			throw LibreriaException.conflict("cart_renewal_already_in_cart");

		return prev;
	}

	private CartItem createCartItem(User user, Book book, ItemType type, int quantity, Rental renewalOf) {
		CartItem item = new CartItem();
		item.setUser(user);
		item.setBook(book);
		item.setType(type);
		item.setQuantity(quantity);
		item.setCreatedAt(Instant.now());
		item.setRenewalOfRental(renewalOf);
		return cartRepo.save(item);
	}

	private User findActiveUser(Long userId) {
		User user = userRepo.findById(userId)
				.orElseThrow(() -> LibreriaException.notFound("user_not_found"));
		if (user.getStatus() != UserStatus.ACTIVE)
			throw LibreriaException.forbidden("user_not_active");
		return user;
	}

	private CartItem findOwnedCartItem(Long cartItemId, Long userId) {
		return cartRepo.findByIdAndUserId(cartItemId, userId)
				.orElseThrow(() -> LibreriaException.notFound("cart_item_not_found"));
	}

	private void checkPhysicalCopies(Book book, int requestedQty) {
		if (book.getAvailableCopies() == null || requestedQty > book.getAvailableCopies())
			throw LibreriaException.conflict("cart_insufficient_copies");
	}

	private boolean isAuthorOf(User user, Book book) {
		return book.getAuthors().stream()
				.anyMatch(a -> a.getUser() != null && a.getUser().getId().equals(user.getId()));
	}
}