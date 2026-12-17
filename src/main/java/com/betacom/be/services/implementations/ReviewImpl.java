package com.betacom.be.services.implementations;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.List;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.ReviewReq;
import com.betacom.be.DTO.output.ReviewDTO;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.ReviewMap;
import com.betacom.be.models.Book;
import com.betacom.be.models.Review;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IReviewRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IReviewServices;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewImpl implements IReviewServices{
	private final IReviewRepository reviewRepository;
	private final IBookRepository bookRepository;
	private final IUserRepository userRepository;
	private final IOrderItemRepository orderItemRepository;
	
	/* ================ PUBBLICO =================*/
	

	@Override
	@Transactional(readOnly = true)
	public Page<ReviewDTO> listByBook(Long bookId, Pageable pageable) {
		findApprovedBook(bookId);
		return reviewRepository.findByBookId(bookId, pageable)
				.map(r -> ReviewMap.buildReviewDTO(r));
	}
	
	/*====================UTENTE================*/

	@Override
	@Transactional(readOnly = true)
	public List<ReviewDTO> listMine(Long userId) {
		
		return ReviewMap.buildReviewDTOList(reviewRepository.findByUserIdOrderByCreatedAtDesc(userId));
	}

	@Override
	@Transactional
	public ReviewDTO create(Long userId, Long bookId, ReviewReq req) {
		Book book = findApprovedBook(bookId);
		
		//l'autore non recensisce i propri libri
		boolean isOwnBook = book.getAuthors().stream()
				.anyMatch(a -> a.getUser() != null && a.getUser().getId().equals(userId));
		if(isOwnBook)
			throw LibreriaException.forbidden("review_own_book");
		//solo chi ha acquistato o noleggiato
		boolean purchased = orderItemRepository.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(userId, bookId, ItemType.PURCHASE, OrderStatus.CANCELLED);
		
		boolean rented = orderItemRepository.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(userId, bookId, ItemType.RENTAL, OrderStatus.CANCELLED);
		if(!purchased && !rented)
			throw LibreriaException.forbidden("review not owned");
		//una sola recensione per utente per libro
		if(reviewRepository.existsByUserIdAndBookId(userId,bookId))
			throw LibreriaException.conflict("review already exists");
		Review review = new Review();
		review.setUser(userRepository.getReferenceById(userId));
		review.setBook(book);
		review.setRating(req.getRating());
		review.setText(req.getText().trim());
		review.setCreatedAt(Instant.now());
		
		Review saved = reviewRepository.save(review);
		log.debug("recensione {} creata da utente {} su libro {}", saved.getId(), userId, bookId);
		return ReviewMap.buildReviewDTO(saved);
		
	}

	@Override
	public ReviewDTO update(Long userId, ReviewReq req) {
		// cerca la recensione solo tra quelle dell'utente: quelle degli altri risultano non trovate
		Review review = reviewRepository.findByIdAndUserId(req.getId(), userId)
				.orElseThrow(() -> LibreriaException.notFound("review not found"));
		review.setRating(req.getRating());
		review.setText(req.getText().trim());
		review.setUpdatedAt(Instant.now());
		
		log.debug("recensione {} modificata da utente {}", review.getId(), userId);
		return ReviewMap.buildReviewDTO(review);
	}

	@Override
	@Transactional
	public void deleteMine(Long userId, Long reviewId) {
		Review review = reviewRepository.findByIdAndUserId(reviewId, userId)
				.orElseThrow(() -> LibreriaException.notFound("review not found"));
		reviewRepository.delete(review);
		log.debug("recensione {} cancellata da utente {}", reviewId, userId);
		
	}
	/*=================ADMIN=============*/

	@Override
	@Transactional
	public void deleteAsAdmin(Long reviewId) {
		Review review = reviewRepository.findById(reviewId)
				.orElseThrow(() -> LibreriaException.notFound("review not found"));
		reviewRepository.delete(review);
		log.debug("recensione {} cancellata dall'admin");
		
	}
	/* ================ SUPPORTO ============== */
	private Book findApprovedBook(Long bookId) {
		Book book = bookRepository.findById(bookId)
				.orElseThrow(() -> LibreriaException.notFound("book not found"));
		if(book.getStatus() != BooksStatus.APPROVED)
			throw LibreriaException.notFound("book not found");
		return book;
	}

}
