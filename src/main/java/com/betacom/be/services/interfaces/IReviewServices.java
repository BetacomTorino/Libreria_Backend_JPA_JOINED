package com.betacom.be.services.interfaces;


import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.betacom.be.DTO.input.ReviewReq;
import com.betacom.be.DTO.output.ReviewDTO;

public interface IReviewServices {
   /* pubblico */
	Page<ReviewDTO> listByBook(Long bookId,Pageable pageable );
	/*utente*/
	List<ReviewDTO> listMine(Long userId);
	ReviewDTO create(Long userId, Long bookId, ReviewReq req);
	ReviewDTO update(Long userId, ReviewReq req);
	void deleteMine(Long userId, Long reviewId);
	
	/*admin*/
	void deleteAsAdmin(Long reviewId);
	

}
