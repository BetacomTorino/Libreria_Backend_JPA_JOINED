package com.betacom.be.services.interfaces;

import java.time.Instant;
import java.util.List;

import com.betacom.be.DTO.output.RentalDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.models.OrderItem;

public interface IRentalServices {
	Long createFromOrderItem(OrderItem item, Long previousRentalId);

	RentalDTO getById(Long id);

	RentalDTO getByIdForUser(Long id, Long userId);

	List<RentalDTO> listByUser(Long userId);

	List<RentalDTO> list(RentalStatus status, BookFormat format);

	void pickUp(Long id);

	void returnRental(Long id);

	void payPenalty(Long id);

	void terminate(Long id);

	void updateDueAt(Long id, Instant newDueAt);

	int updateExpired();

	int cancelUnclaimedReservations();
}
