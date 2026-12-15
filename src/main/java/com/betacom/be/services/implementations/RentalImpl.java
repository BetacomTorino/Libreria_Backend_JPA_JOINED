package com.betacom.be.services.implementations;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.output.RentalDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.RentalMap;
import com.betacom.be.models.Book;
import com.betacom.be.models.OrderItem;
import com.betacom.be.models.Rental;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.services.interfaces.IRentalServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class RentalImpl implements IRentalServices {
	private static final List<RentalStatus> IN_PROGRESS = List.of(
			RentalStatus.RESERVED,
			RentalStatus.ACTIVE,
			RentalStatus.OVERDUE);

	private static final List<RentalStatus> TERMINABLE = List.of(
			RentalStatus.RESERVED,
			RentalStatus.SCHEDULED,
			RentalStatus.ACTIVE,
			RentalStatus.OVERDUE);

	private final IRentalRepository rentalR;

	@Value("${rental.duration-days:30}")
	private int durationDays;

	@Value("${rental.renewal-window-days:5}")
	private int renewalWindowDays;

	@Value("${rental.pickup-deadline-days:7}")
	private int pickupDeadlineDays;

	@Value("${rental.penalty-per-day:0.50}")
	private BigDecimal penaltyPerDay;

	@Override
	@Transactional
	public Long createFromOrderItem(OrderItem item, Long previousRentalId) {
		log.debug("createFromOrderItem: item {}, previous {}", item.getId(), previousRentalId);

		if (item.getType() != ItemType.RENTAL)
			throw new LibreriaException("rental_order_item_not_rental");

		if (rentalR.existsByOrderItemId(item.getId()))
			throw LibreriaException.conflict("rental_already_exists_for_order_item");

		User user = item.getOrder().getUser();
		Book book = item.getBook();

		Rental r = new Rental();
		r.setOrderItem(item);
		r.setUser(user);
		r.setBook(book);

		if (previousRentalId != null) {
			prepareRenewal(r, previousRentalId);
		} else {
			prepareNewRental(r);
		}

		Long id = rentalR.save(r).getId();
		log.debug("creato noleggio {} con stato {}", id, r.getStatus());
		return id;
	}

	private void prepareNewRental(Rental r) {
		if (rentalR.existsByUserIdAndBookIdAndStatusIn(r.getUser().getId(), r.getBook().getId(), IN_PROGRESS))
			throw LibreriaException.conflict("rental_already_in_progress");

		if (r.getBook().getFormat() == BookFormat.PHYSICAL) {
			r.setStatus(RentalStatus.RESERVED);
		} else {
			Instant now = Instant.now();
			r.setStatus(RentalStatus.ACTIVE);
			r.setStartAt(now);
			r.setDueAt(now.plus(durationDays, ChronoUnit.DAYS));
		}
	}

	private void prepareRenewal(Rental r, Long previousId) {
		Rental prev = findRental(previousId);

		if (!prev.getUser().getId().equals(r.getUser().getId())
				|| !prev.getBook().getId().equals(r.getBook().getId()))
			throw new LibreriaException("rental_renewal_mismatch");

		if (prev.getStatus() != RentalStatus.ACTIVE)
			throw LibreriaException.conflict("rental_renewal_not_active");

		Instant now = Instant.now();
		Instant windowStart = prev.getDueAt().minus(renewalWindowDays, ChronoUnit.DAYS);
		if (now.isBefore(windowStart))
			throw LibreriaException.conflict("rental_renewal_too_early");

		if (rentalR.findByPreviousRentalId(prev.getId()).isPresent())
			throw LibreriaException.conflict("rental_already_renewed");

		r.setPreviousRental(prev);
		r.setStatus(RentalStatus.SCHEDULED);
		r.setStartAt(prev.getDueAt());
		r.setDueAt(prev.getDueAt().plus(durationDays, ChronoUnit.DAYS));
	}

	@Override
	@Transactional(readOnly = true)
	public RentalDTO getById(Long id) {
		log.debug("getById: {}", id);
		return RentalMap.buildRentalDTO(findRental(id));
	}

	@Override
	@Transactional(readOnly = true)
	public RentalDTO getByIdForUser(Long id, Long userId) {
		log.debug("getByIdForUser: {} utente {}", id, userId);
		Rental r = rentalR.findByIdAndUserId(id, userId)
				.orElseThrow(() -> LibreriaException.notFound("rental_not_found"));
		return RentalMap.buildRentalDTO(r);
	}

	@Override
	@Transactional(readOnly = true)
	public List<RentalDTO> listByUser(Long userId) {
		log.debug("listByUser: {}", userId);
		return RentalMap.buildRentalDTOList(rentalR.findByUserIdOrderByIdDesc(userId));
	}

	@Override
	@Transactional(readOnly = true)
	public List<RentalDTO> list(RentalStatus status, BookFormat format) {
		log.debug("list: status {}, format {}", status, format);
		List<Rental> rentals;
		if (status != null && format != null)
			rentals = rentalR.findByStatusAndBookFormatOrderByIdDesc(status, format);
		else if (status != null)
			rentals = rentalR.findByStatusOrderByIdDesc(status);
		else if (format != null)
			rentals = rentalR.findByBookFormatOrderByIdDesc(format);
		else
			rentals = rentalR.findAllByOrderByIdDesc();
		return RentalMap.buildRentalDTOList(rentals);
	}

	@Override
	@Transactional
	public void pickUp(Long id) {
		log.debug("pickUp: {}", id);
		Rental r = findRental(id);

		checkPhysical(r);
		if (r.getStatus() != RentalStatus.RESERVED)
			throw LibreriaException.conflict("rental_pickup_not_reserved");

		Instant now = Instant.now();
		r.setPickedUpAt(now);
		r.setStartAt(now);
		r.setDueAt(now.plus(durationDays, ChronoUnit.DAYS));
		r.setStatus(RentalStatus.ACTIVE);
	}

	@Override
	@Transactional
	public void returnRental(Long id) {
		log.debug("returnRental: {}", id);
		Rental r = findRental(id);

		checkPhysical(r);
		if (r.getStatus() != RentalStatus.ACTIVE && r.getStatus() != RentalStatus.OVERDUE)
			throw LibreriaException.conflict("rental_return_not_active");

		Instant now = Instant.now();
		r.setReturnedAt(now);
		r.setStatus(RentalStatus.RETURNED);

		if (now.isAfter(r.getDueAt())) {
			long secondsLate = Duration.between(r.getDueAt(), now).getSeconds();
			long daysLate = (secondsLate + 86_399) / 86_400;
			r.setPenaltyAmount(penaltyPerDay.multiply(BigDecimal.valueOf(daysLate)));
		}

		cancelQueuedRenewal(r);

		releaseCopy(r.getBook());
	}

	@Override
	@Transactional
	public void payPenalty(Long id) {
		log.debug("payPenalty: {}", id);
		Rental r = findRental(id);

		if (r.getPenaltyAmount() == null)
			throw LibreriaException.conflict("rental_no_penalty");
		if (r.getPenaltyPaidAt() != null)
			throw LibreriaException.conflict("rental_penalty_already_paid");

		r.setPenaltyPaidAt(Instant.now());
	}

	@Override
	@Transactional
	public void terminate(Long id) {
		log.debug("terminate: {}", id);
		Rental r = findRental(id);

		if (!TERMINABLE.contains(r.getStatus()))
			throw LibreriaException.conflict("rental_terminate_not_in_progress");

		boolean holdsCopy = r.getStatus() != RentalStatus.SCHEDULED;
		r.setStatus(RentalStatus.TERMINATED);

		cancelQueuedRenewal(r);

		if (holdsCopy)
			releaseCopy(r.getBook());
	}

	@Override
	@Transactional
	public void updateDueAt(Long id, Instant newDueAt) {
		log.debug("updateDueAt: {} -> {}", id, newDueAt);
		Rental r = findRental(id);

		if (r.getStatus() != RentalStatus.ACTIVE
				&& r.getStatus() != RentalStatus.OVERDUE
				&& r.getStatus() != RentalStatus.SCHEDULED)
			throw LibreriaException.conflict("rental_due_date_invalid_status");

		if (newDueAt.isBefore(r.getStartAt()))
			throw new LibreriaException("rental_due_date_before_start");

		r.setDueAt(newDueAt);

		if (r.getStatus() == RentalStatus.OVERDUE && newDueAt.isAfter(Instant.now()))
			r.setStatus(RentalStatus.ACTIVE);

		Optional<Rental> renewal = rentalR.findByPreviousRentalId(r.getId());
		if (renewal.isPresent() && renewal.get().getStatus() == RentalStatus.SCHEDULED) {
			Rental next = renewal.get();
			next.setStartAt(newDueAt);
			next.setDueAt(newDueAt.plus(durationDays, ChronoUnit.DAYS));
		}
	}

	@Override
	@Transactional
	public int updateExpired() {
		Instant now = Instant.now();
		List<Rental> expired = rentalR.findByStatusAndDueAtBefore(RentalStatus.ACTIVE, now);

		for (Rental r : expired) {
			Optional<Rental> renewal = rentalR.findByPreviousRentalId(r.getId());

			if (renewal.isPresent() && renewal.get().getStatus() == RentalStatus.SCHEDULED) {
				Rental next = renewal.get();
				r.setStatus(RentalStatus.EXPIRED);
				next.setStatus(RentalStatus.ACTIVE);
				next.setPickedUpAt(r.getPickedUpAt());
			} else if (r.getBook().getFormat() == BookFormat.PHYSICAL) {
				r.setStatus(RentalStatus.OVERDUE);
			} else {
				r.setStatus(RentalStatus.EXPIRED);
			}
		}

		if (!expired.isEmpty())
			log.info("updateExpired: aggiornati {} noleggi", expired.size());
		return expired.size();
	}

	@Override
	@Transactional
	public int cancelUnclaimedReservations() {
		Instant limit = Instant.now().minus(pickupDeadlineDays, ChronoUnit.DAYS);
		List<Rental> unclaimed = rentalR.findByStatusAndOrderItemOrderCreatedAtBefore(RentalStatus.RESERVED, limit);

		for (Rental r : unclaimed) {
			r.setStatus(RentalStatus.CANCELLED);
			releaseCopy(r.getBook());
		}

		if (!unclaimed.isEmpty())
			log.info("cancelUnclaimedReservations: annullate {} prenotazioni", unclaimed.size());
		return unclaimed.size();
	}

	private Rental findRental(Long id) {
		return rentalR.findById(id)
				.orElseThrow(() -> LibreriaException.notFound("rental_not_found"));
	}

	private void checkPhysical(Rental r) {
		if (r.getBook().getFormat() != BookFormat.PHYSICAL)
			throw new LibreriaException("rental_physical_only");
	}

	private void cancelQueuedRenewal(Rental r) {
		rentalR.findByPreviousRentalId(r.getId())
				.filter(next -> next.getStatus() == RentalStatus.SCHEDULED)
				.ifPresent(next -> next.setStatus(RentalStatus.CANCELLED));
	}

	private void releaseCopy(Book book) {
		if (book.getFormat() == BookFormat.PHYSICAL && book.getAvailableCopies() != null)
			book.setAvailableCopies(book.getAvailableCopies() + 1);
	}
}
