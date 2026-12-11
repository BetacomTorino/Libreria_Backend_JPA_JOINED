package com.betacom.be.mapper;

import java.util.List;

import com.betacom.be.DTO.output.RentalDTO;
import com.betacom.be.models.Rental;

public class RentalMap {
	private RentalMap() {
	}

	public static RentalDTO buildRentalDTO(Rental r) {
		return RentalDTO.builder()
				.id(r.getId())
				.orderItemId(r.getOrderItem().getId())
				.userId(r.getUser().getId())
				.username(r.getUser().getUsername())
				.bookId(r.getBook().getId())
				.bookTitle(r.getBook().getTitle())
				.bookFormat(r.getBook().getFormat())
				.previousRentalId(r.getPreviousRental() != null ? r.getPreviousRental().getId() : null)
				.status(r.getStatus())
				.pickedUpAt(r.getPickedUpAt())
				.startAt(r.getStartAt())
				.dueAt(r.getDueAt())
				.returnedAt(r.getReturnedAt())
				.penaltyAmount(r.getPenaltyAmount())
				.penaltyPaidAt(r.getPenaltyPaidAt())
				.build();
	}

	public static List<RentalDTO> buildRentalDTOList(List<Rental> rentals) {
		return rentals.stream()
				.map(RentalMap::buildRentalDTO)
				.toList();
	}
}
