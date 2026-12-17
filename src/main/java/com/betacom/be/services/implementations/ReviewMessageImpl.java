package com.betacom.be.services.implementations;

import java.lang.classfile.TypeAnnotation.ThrowsTarget;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.ReviewMessageReq;
import com.betacom.be.DTO.output.ReviewMessageDTO;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.ReviewMessageMap;
import com.betacom.be.models.Review;
import com.betacom.be.models.ReviewMessage;
import com.betacom.be.repositories.IReviewMessageRepository;
import com.betacom.be.repositories.IReviewRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IReviewMessageServices;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewMessageImpl implements IReviewMessageServices{
	private final IReviewMessageRepository messageRepository;
	private final IReviewRepository reviewRepository;
	private final IUserRepository userRepository;
    
	/*============== PUBBLICO =============*/
	@Override
	@Transactional(readOnly = true)
	public List<ReviewMessageDTO> listByReview(Long reviewId) {
		Review review = findReview(reviewId);
		Long reviewerId = review.getUser().getId();
		return ReviewMessageMap.buildReviewMessageDTO(
				messageRepository.findByReviewIdOrderByCreatedAtAscIdAsc(reviewId),reviewerId);
		
	}
	/*================ RECENSORE/AUTORE ============== */

	@Override
	@Transactional
	public ReviewMessageDTO create(Long userId, Long reviewId, ReviewMessageReq req) {
		Review review = findReview(reviewId);
		Long reviewerId = review.getUser().getId();
		boolean isReviewer = reviewerId.equals(userId);
		boolean isAuthor = isBookAuthor(review, userId);
		//possono scrivere solo il recensore e l'autore del libro
		if(!isReviewer && !isAuthor)
			throw LibreriaException.forbidden("review message not participant");
		Optional<ReviewMessage> last = messageRepository.findFirstByReviewIdOrderByCreatedAtDescIdDesc(reviewId);
		if(last.isEmpty()) {
			//il primo messaggio è sempre dell'autore
			if(!isAuthor)
				throw LibreriaException.forbidden("review message author first");
			
		}else {
			//alternanza 
			boolean lastFromReviewer = last.get().getSender().getId().equals(reviewerId);
			if(isReviewer == lastFromReviewer)
				throw LibreriaException.conflict("review message wait reply");
		}
		ReviewMessage message = new ReviewMessage();
		message.setReview(review);
		message.setSender(userRepository.getReferenceById(userId));
		message.setText(req.getText().trim());
		message.setCreatedAt(Instant.now());
		
		ReviewMessage saved = messageRepository.save(message);
		log.debug("messaggio {} sulla recensione {} da utente {}", saved.getId(), reviewId,userId);
		return ReviewMessageMap.buildReviewMessageDTO(saved, reviewerId);
	}

	@Override
	@Transactional
	public ReviewMessageDTO update(Long userId, ReviewMessageReq req) {
		// solo i propri messaggi: quelli degli altri risultano non trovati
		ReviewMessage message = messageRepository.findByIdAndSenderId(req.getId(), userId)
				.orElseThrow(() -> LibreriaException.notFound("review message not found"));
		//si modifica solo l'ultimo messaggio della conversazione
		Long reviewId = message.getReview().getId();
		ReviewMessage last = messageRepository.findFirstByReviewIdOrderByCreatedAtDescIdDesc(reviewId)
				.orElseThrow(() -> LibreriaException.notFound("review message not found"));
		if(!last.getId().equals(message.getId()))
			throw LibreriaException.conflict("review message not last");
		message.setText(req.getText().trim());
		message.setUpdatedAt(Instant.now());
		
		log.debug("messaggio {} modificato dall'utente {}", message.getId(),userId);
		return ReviewMessageMap.buildReviewMessageDTO(message, message.getReview().getUser().getId());
		
	
	}

	/* ===================== ADMIN ===================== */

	@Override
	@Transactional
	public void deleteAsAdmin(Long messageId) {
		ReviewMessage message = messageRepository.findById(messageId)
				.orElseThrow(() -> LibreriaException.notFound("review_message_not_found"));
		messageRepository.delete(message);
		log.debug("messaggio {} cancellato dall'admin", messageId);
	}

	/* ===================== SUPPORTO ===================== */

	private Review findReview(Long reviewId) {
		return reviewRepository.findById(reviewId)
				.orElseThrow(() -> LibreriaException.notFound("review_not_found"));
	}

	/** true se l'utente è collegato a uno degli autori del libro recensito. */
	private boolean isBookAuthor(Review review, Long userId) {
		return review.getBook().getAuthors().stream()
				.anyMatch(a -> a.getUser() != null && a.getUser().getId().equals(userId));
	}
}


