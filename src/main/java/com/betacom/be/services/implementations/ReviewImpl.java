package com.betacom.be.services.implementations;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.ReviewMessageReq;
import com.betacom.be.DTO.input.ReviewReq;
import com.betacom.be.DTO.output.ReviewDTO;
import com.betacom.be.DTO.output.ReviewMessageDTO;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.mapper.ReviewMap;
import com.betacom.be.mapper.ReviewMessageMap;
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
import com.betacom.be.services.interfaces.IReviewServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/*
 * BOZZA. Eccezioni ancora generiche (new Exception("...")): sostituirle con le
 * eccezioni custom del collega appena mergiate.
 * Regole di business V5/V6/V7 implementate (vedi commenti nei metodi).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewImpl implements IReviewServices {

	private final IReviewRepository reviewRepo;
	private final IReviewMessageRepository reviewMessageRepo;
	private final IBookRepository bookRepo;
	private final IUserRepository userRepo;
	private final IOrderItemRepository orderItemRepo;
	private final IRentalRepository rentalRepo;

	/** Stati che indicano un noleggio realmente avvenuto (il libro e' stato preso).
	 *  Esclude RESERVED/SCHEDULED (non ancora iniziato) e CANCELLED.
	 *  TODO: confermare l'insieme con il gruppo noleggi. */
	private static final Set<RentalStatus> NOLEGGI_VALIDI = EnumSet.of(
			RentalStatus.ACTIVE, RentalStatus.OVERDUE, RentalStatus.RETURNED,
			RentalStatus.EXPIRED, RentalStatus.TERMINATED);

	/* ===================== RECENSIONI ===================== */

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ReviewDTO create(Long bookId, Long userId, ReviewReq req) throws Exception {
		log.debug("create recensione: book={} user={} {}", bookId, userId, req);

		User user = userRepo.findById(userId)
				.orElseThrow(() -> new Exception("Utente non trovato"));
		Book book = bookRepo.findById(bookId)
				.orElseThrow(() -> new Exception("Libro non trovato"));

		// V6: un autore non recensisce i propri libri
		if (isAuthorOf(user, book))
			throw new Exception("Non puoi recensire un tuo libro");

		// V5: recensione solo dopo acquisto o noleggio del libro
		if (!haAcquistatoONoleggiato(userId, bookId))
			throw new Exception("Puoi recensire solo libri che hai acquistato o noleggiato");

		// UNIQUE (user_id, book_id): una sola recensione per utente/libro
		if (reviewRepo.existsByUserIdAndBookId(userId, bookId))
			throw new Exception("Hai gia' recensito questo libro");

		Review r = new Review();
		r.setUser(user);
		r.setBook(book);
		r.setRating(req.getRating());
		r.setText(req.getText());
		r.setCreatedAt(Instant.now());

		reviewRepo.save(r);
		log.debug("creata recensione {}", r.getId());
		return ReviewMap.buildReviewDTO(r);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ReviewDTO update(Long userId, ReviewReq req) throws Exception {
		log.debug("update recensione {} di user {}", req.getId(), userId);

		// findByIdAndUserId: si modifica solo la propria recensione
		Review r = reviewRepo.findByIdAndUserId(req.getId(), userId)
				.orElseThrow(() -> new Exception("Recensione non trovata"));

		r.setRating(req.getRating());
		r.setText(req.getText());
		r.setUpdatedAt(Instant.now());

		reviewRepo.save(r);
		return ReviewMap.buildReviewDTO(r);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void delete(Long reviewId, Long userId) throws Exception {
		Review r = reviewRepo.findByIdAndUserId(reviewId, userId)
				.orElseThrow(() -> new Exception("Recensione non trovata"));

		reviewRepo.delete(r); // i messaggi cadono in cascata (cascade + orphanRemoval)
		log.debug("eliminata recensione {}", reviewId);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<ReviewDTO> listByBook(Long bookId, Pageable pageable) throws Exception {
		if (!bookRepo.existsById(bookId))
			throw new Exception("Libro non trovato");

		// ordinamento di default: piu' recenti prima
		Pageable effective = pageable.getSort().isSorted()
				? pageable
				: PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
						Sort.by(Sort.Direction.DESC, "createdAt"));

		return reviewRepo.findByBookId(bookId, effective)
				.map(r -> ReviewMap.buildReviewDTO(r));
	}

	@Override
	@Transactional(readOnly = true)
	public Double averageRating(Long bookId) throws Exception {
		if (!bookRepo.existsById(bookId))
			throw new Exception("Libro non trovato");

		return reviewRepo.findAverageRatingByBookId(bookId);
	}

	/* ===================== CONVERSAZIONE ===================== */

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ReviewMessageDTO addMessage(Long reviewId, Long senderId, ReviewMessageReq req) throws Exception {
		log.debug("addMessage recensione {} da sender {}", reviewId, senderId);

		Review r = reviewRepo.findById(reviewId)
				.orElseThrow(() -> new Exception("Recensione non trovata"));
		User sender = userRepo.findById(senderId)
				.orElseThrow(() -> new Exception("Utente non trovato"));

		// V7: solo il recensore o l'autore del libro partecipano alla conversazione
		boolean isRecensore = sender.getId().equals(r.getUser().getId());
		boolean isAutore = isAuthorOf(sender, r.getBook());
		if (!isRecensore && !isAutore)
			throw new Exception("Solo il recensore o l'autore possono scrivere nella conversazione");

		ReviewMessage last = reviewMessageRepo
				.findFirstByReviewIdOrderByCreatedAtDescIdDesc(reviewId)
				.orElse(null);

		// V7: il primo messaggio deve essere dell'autore
		if (last == null && !isAutore)
			throw new Exception("Il primo messaggio deve essere scritto dall'autore");

		// V7 (alternanza): niente due messaggi di fila dallo stesso mittente
		if (last != null && last.getSender().getId().equals(senderId))
			throw new Exception("Devi attendere la risposta dell'altro utente");

		ReviewMessage m = new ReviewMessage();
		m.setReview(r);
		m.setSender(sender);
		m.setText(req.getText());
		m.setCreatedAt(Instant.now());

		reviewMessageRepo.save(m);
		return ReviewMessageMap.buildReviewMessageDTO(m, r.getUser().getId());
	}

	@Override
	@Transactional(readOnly = true)
	public List<ReviewMessageDTO> listMessages(Long reviewId) throws Exception {
		Review r = reviewRepo.findById(reviewId)
				.orElseThrow(() -> new Exception("Recensione non trovata"));

		List<ReviewMessage> messages = reviewMessageRepo
				.findByReviewIdOrderByCreatedAtAscIdAsc(reviewId);

		return ReviewMessageMap.buildReviewMessageDTO(messages, r.getUser().getId());
	}

	/* ===================== METODI DI SUPPORTO ===================== */

	/** V6: true se l'utente e' uno degli autori collegati al libro (stessa logica di OrderImpl). */
	private boolean isAuthorOf(User user, Book book) {
		return book.getAuthors().stream()
				.anyMatch(a -> a.getUser() != null && a.getUser().getId().equals(user.getId()));
	}

	/** V5: true se l'utente ha acquistato (ordine non annullato) oppure noleggiato il libro. */
	private boolean haAcquistatoONoleggiato(Long userId, Long bookId) {
		boolean acquistato = orderItemRepo.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
				userId, bookId, ItemType.PURCHASE, OrderStatus.CANCELLED);
		boolean noleggiato = rentalRepo.existsByUserIdAndBookIdAndStatusIn(
				userId, bookId, NOLEGGI_VALIDI);
		return acquistato || noleggiato;
	}
}
