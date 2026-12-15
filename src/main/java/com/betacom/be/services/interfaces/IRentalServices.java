package com.betacom.be.services.interfaces;

import java.time.Instant;
import java.util.List;

import com.betacom.be.DTO.output.RentalDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.models.OrderItem;

public interface IRentalServices {
	Long createFromOrderItem(OrderItem item, Long previousRentalId) throws Exception;

	RentalDTO getById(Long id) throws Exception;

	RentalDTO getByIdForUser(Long id, Long userId) throws Exception;

	List<RentalDTO> listByUser(Long userId);

	List<RentalDTO> list(RentalStatus status, BookFormat format);

	void pickUp(Long id) throws Exception;

	void returnRental(Long id) throws Exception;

	void payPenalty(Long id) throws Exception;

	void terminate(Long id) throws Exception;

	void updateDueAt(Long id, Instant newDueAt) throws Exception;

	int updateExpired();

	int cancelUnclaimedReservations();
}
