package com.betacom.be.unit;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.betacom.be.scheduler.RentalScheduler;
import com.betacom.be.services.interfaces.IRentalServices;

/** Unit test di RentalScheduler: verifica solo la delega ai job del service. */
@ExtendWith(MockitoExtension.class)
class RentalSchedulerTest {

	@Mock private IRentalServices rentalS;
	@InjectMocks private RentalScheduler scheduler;

	@Test
	void updateExpiredRentals_delegatesToService() {
		scheduler.updateExpiredRentals();
		verify(rentalS).updateExpired();
	}

	@Test
	void cancelUnclaimedReservations_delegatesToService() {
		scheduler.cancelUnclaimedReservations();
		verify(rentalS).cancelUnclaimedReservations();
	}
}
