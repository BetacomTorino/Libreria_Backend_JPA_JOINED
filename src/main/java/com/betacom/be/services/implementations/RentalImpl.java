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
	public Long createFromOrderItem(OrderItem item, Long previousRentalId) throws Exception {
		log.debug("createFromOrderItem: item {}, previous {}", item.getId(), previousRentalId);

		if (item.getType() != ItemType.RENTAL)
			throw new Exception("La riga d'ordine non e' un noleggio");

		if (rentalR.existsByOrderItemId(item.getId()))
			throw new Exception("Esiste gia' un noleggio per questa riga d'ordine");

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

	private void prepareNewRental(Rental r) throws Exception {
		if (rentalR.existsByUserIdAndBookIdAndStatusIn(r.getUser().getId(), r.getBook().getId(), IN_PROGRESS))
			throw new Exception("Hai gia' un noleggio in corso per questo libro");

		if (r.getBook().getFormat() == BookFormat.PHYSICAL) {
			r.setStatus(RentalStatus.RESERVED);
		} else {
			Instant now = Instant.now();
			r.setStatus(RentalStatus.ACTIVE);
			r.setStartAt(now);
			r.setDueAt(now.plus(durationDays, ChronoUnit.DAYS));
		}
	}

	private void prepareRenewal(Rental r, Long previousId) throws Exception {
		Rental prev = findRental(previousId);

		if (!prev.getUser().getId().equals(r.getUser().getId())
				|| !prev.getBook().getId().equals(r.getBook().getId()))
			throw new Exception("Il rinnovo deve riguardare lo stesso utente e lo stesso libro");

		if (prev.getStatus() != RentalStatus.ACTIVE)
			throw new Exception("Si puo' rinnovare solo un noleggio attivo e non in ritardo");

		Instant now = Instant.now();
		Instant windowStart = prev.getDueAt().minus(renewalWindowDays, ChronoUnit.DAYS);
		if (now.isBefore(windowStart))
			throw new Exception("Il rinnovo e' possibile solo negli ultimi " + renewalWindowDays + " giorni del noleggio");

		if (rentalR.findByPreviousRentalId(prev.getId()).isPresent())
			throw new Exception("Questo noleggio e' gia' stato rinnovato");

		r.setPreviousRental(prev);
		r.setStatus(RentalStatus.SCHEDULED);
		r.setStartAt(prev.getDueAt());
		r.setDueAt(prev.getDueAt().plus(durationDays, ChronoUnit.DAYS));
	}

	@Override
	@Transactional(readOnly = true)
	public RentalDTO getById(Long id) throws Exception {
		log.debug("getById: {}", id);
		return RentalMap.buildRentalDTO(findRental(id));
	}

	@Override
	@Transactional(readOnly = true)
	public RentalDTO getByIdForUser(Long id, Long userId) throws Exception {
		log.debug("getByIdForUser: {} utente {}", id, userId);
		Rental r = rentalR.findByIdAndUserId(id, userId)
				.orElseThrow(() -> new Exception("Noleggio non trovato: " + id));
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
	public void pickUp(Long id) throws Exception {
		log.debug("pickUp: {}", id);
		Rental r = findRental(id);

		checkPhysical(r);
		if (r.getStatus() != RentalStatus.RESERVED)
			throw new Exception("Si puo' ritirare solo un noleggio prenotato");

		Instant now = Instant.now();
		r.setPickedUpAt(now);
		r.setStartAt(now);
		r.setDueAt(now.plus(durationDays, ChronoUnit.DAYS));
		r.setStatus(RentalStatus.ACTIVE);
	}

	@Override
	@Transactional
	public void returnRental(Long id) throws Exception {
		log.debug("returnRental: {}", id);
		Rental r = findRental(id);

		checkPhysical(r);
		if (r.getStatus() != RentalStatus.ACTIVE && r.getStatus() != RentalStatus.OVERDUE)
			throw new Exception("Si puo' restituire solo un noleggio attivo o in ritardo");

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
	public void payPenalty(Long id) throws Exception {
		log.debug("payPenalty: {}", id);
		Rental r = findRental(id);

		if (r.getPenaltyAmount() == null)
			throw new Exception("Questo noleggio non ha penali");
		if (r.getPenaltyPaidAt() != null)
			throw new Exception("La penale e' gia' stata pagata");

		r.setPenaltyPaidAt(Instant.now());
	}

	@Override
	@Transactional
	public void terminate(Long id) throws Exception {
		log.debug("terminate: {}", id);
		Rental r = findRental(id);

		if (!TERMINABLE.contains(r.getStatus()))
			throw new Exception("Si puo' terminare solo un noleggio in corso");

		boolean holdsCopy = r.getStatus() != RentalStatus.SCHEDULED;
		r.setStatus(RentalStatus.TERMINATED);

		cancelQueuedRenewal(r);

		if (holdsCopy)
			releaseCopy(r.getBook());
	}

	@Override
	@Transactional
	public void updateDueAt(Long id, Instant newDueAt) throws Exception {
		log.debug("updateDueAt: {} -> {}", id, newDueAt);
		Rental r = findRental(id);

		if (r.getStatus() != RentalStatus.ACTIVE
				&& r.getStatus() != RentalStatus.OVERDUE
				&& r.getStatus() != RentalStatus.SCHEDULED)
			throw new Exception("La scadenza si modifica solo per noleggi attivi, in ritardo o in coda");

		if (newDueAt.isBefore(r.getStartAt()))
			throw new Exception("La scadenza non puo' essere prima dell'inizio del noleggio");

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

	private Rental findRental(Long id) throws Exception {
		return rentalR.findById(id)
				.orElseThrow(() -> new Exception("Noleggio non trovato: " + id));
	}

	private void checkPhysical(Rental r) throws Exception {
		if (r.getBook().getFormat() != BookFormat.PHYSICAL)
			throw new Exception("Operazione possibile solo per i libri fisici");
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
