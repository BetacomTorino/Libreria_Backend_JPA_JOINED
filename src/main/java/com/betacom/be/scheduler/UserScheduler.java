package com.betacom.be.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.betacom.be.services.interfaces.IUserServices;

import lombok.RequiredArgsConstructor;

/** Job sugli account. @EnableScheduling e' gia' in RentalScheduler. */
@Component
@RequiredArgsConstructor
public class UserScheduler {

	private final IUserServices userS;

	/** Ogni ora: con il PC spento di notte un job notturno non girerebbe mai. */
	@Scheduled(cron = "${user.job.cron:0 0 * * * *}")
	public void anonymizeExpired() {
		userS.anonymizeExpired();
	}
}
