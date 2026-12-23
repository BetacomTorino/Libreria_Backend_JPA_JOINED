package com.betacom.be.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.output.StatsDTO;
import com.betacom.be.services.interfaces.IStatsServices;

import lombok.RequiredArgsConstructor;

/** Statistiche (RF-STAT). /api/admin/** e' riservato agli admin in SecurityConfig. */
@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class StatsController {

	private final IStatsServices statsS;

	@GetMapping
	public ResponseEntity<StatsDTO> getStats() {
		return ResponseEntity.ok(statsS.getStats());
	}
}