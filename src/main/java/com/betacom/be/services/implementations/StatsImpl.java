package com.betacom.be.services.implementations;

import java.math.BigDecimal;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.output.StatsDTO;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.DeliveryMethod;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.enums.RequestStatus;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.repositories.IAuthorRequestRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IOrderRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IStatsServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Dashboard admin: i conti li fa il database, qui si raccolgono i risultati. */
@Slf4j
@RequiredArgsConstructor
@Service
public class StatsImpl implements IStatsServices {

	/** RF-STAT-2: "top 5". */
	private static final Limit TOP = Limit.of(5);

	private final IOrderRepository orderRep;
	private final IOrderItemRepository orderItemRep;
	private final IRentalRepository rentalRep;
	private final IUserRepository userRep;
	private final IBookRepository bookRep;
	private final IAuthorRequestRepository authorRequestRep;

	@Transactional(readOnly = true)
	@Override
	public StatsDTO getStats() {
		log.debug("getStats");

		BigDecimal purchases = orderItemRep.sumPurchaseRevenue();
		BigDecimal rentals = rentalRep.sumRentalRevenue();
		BigDecimal penalties = rentalRep.sumPaidPenalties();

		return StatsDTO.builder()
				.orderCount(orderRep.countByStatusNot(OrderStatus.CANCELLED))
				.purchaseRevenue(purchases)
				.rentalRevenue(rentals)
				.penaltyRevenue(penalties)
				.totalRevenue(purchases.add(rentals).add(penalties))
				.topSold(orderItemRep.findTopSold(TOP))
				.topRented(rentalRep.findTopRented(TOP))
				// gli account eliminati restano nel DB ma non sono piu' utenti
				.registeredUsers(userRep.countByStatusNot(UserStatus.DELETED))
				.activeRentals(rentalRep.countByStatus(RentalStatus.ACTIVE))
				.overdueRentals(rentalRep.countByStatus(RentalStatus.OVERDUE))
				.pendingBooks(bookRep.countByStatus(BooksStatus.PENDING))
				.pendingAuthorRequests(authorRequestRep.countByStatus(RequestStatus.PENDING))
				// PAID con ritiro in negozio non si spedisce, quindi non si conta
				.ordersToShip(orderRep.countByStatusAndDeliveryMethod(OrderStatus.PAID, DeliveryMethod.SHIPPING))
				.build();
	}
}
