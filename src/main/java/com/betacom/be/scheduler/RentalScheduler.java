package com.betacom.be.scheduler;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import com.betacom.be.services.interfaces.IRentalServices;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class RentalScheduler {
	private final IRentalServices rentalS;

	@Scheduled(cron = "${rental.job.cron:0 0 * * * *}")
	public void updateExpiredRentals() {
		rentalS.updateExpired();
	}

	@Scheduled(cron = "${rental.job.cron:0 0 * * * *}")
	public void cancelUnclaimedReservations() {
		rentalS.cancelUnclaimedReservations();
	}
}
