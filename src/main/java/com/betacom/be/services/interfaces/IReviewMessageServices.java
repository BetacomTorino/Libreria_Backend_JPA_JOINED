package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.ReviewMessageReq;
import com.betacom.be.DTO.output.ReviewMessageDTO;

public interface IReviewMessageServices {
	/* pubblico */
	List<ReviewMessageDTO> listByReview(Long reviewId);
	/* recensore o autore del libro */
	ReviewMessageDTO create(Long userId, Long reviewId, ReviewMessageReq req);
	ReviewMessageDTO update(Long userId, ReviewMessageReq req);
	
	/* admin */
	void deleteAsAdmin (Long messageId);

}
