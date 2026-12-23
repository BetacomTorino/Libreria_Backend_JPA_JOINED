package com.betacom.be.DTO.output;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Numeri della dashboard admin (RF-STAT-1, 2, 3). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StatsDTO {

	// RF-STAT-1: ordini e incasso
	/** Ordini non annullati. */
	private long orderCount;
	private BigDecimal purchaseRevenue;
	private BigDecimal rentalRevenue;
	/** Solo le penali gia' pagate. */
	private BigDecimal penaltyRevenue;
	/** Somma dei tre importi sopra. */
	private BigDecimal totalRevenue;

	// RF-STAT-2: classifiche (al massimo 5 libri)
	private List<TopBookDTO> topSold;
	private List<TopBookDTO> topRented;

	// RF-STAT-3: contatori
	private long registeredUsers;
	private long activeRentals;
	private long overdueRentals;
	private long pendingBooks;
	private long pendingAuthorRequests;
	private long ordersToShip;
}