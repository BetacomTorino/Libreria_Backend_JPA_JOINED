package com.betacom.be.services.interfaces;

import com.betacom.be.DTO.output.StatsDTO;

public interface IStatsServices {

	/** RF-STAT-1, 2, 3: tutti i numeri della dashboard admin. */
	StatsDTO getStats();
}
