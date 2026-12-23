package com.betacom.be.DTO.output;

import java.time.Instant;
import java.util.List;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.RentalStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Un libro di "La mia libreria" (RF-LIB-1): acquistato, a noleggio o entrambi.
 * I flag can... e renewable dicono al frontend quali pulsanti mostrare.
 * I campi null (es. dueAt per un libro solo acquistato) non vengono inviati.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LibraryItemDTO {
	private Long bookId;
	private String title;
	private List<String> authors;
	private String coverPath;
	private BookFormat format;

	// acquisto
	private boolean purchased;
	/** Data del primo acquisto. */
	private Instant purchasedAt;

	// noleggio in corso
	private Long rentalId;
	private RentalStatus rentalStatus;
	private Instant dueAt;
	/** Nuova scadenza, se il rinnovo e' gia' stato pagato. */
	private Instant renewalDueAt;

	// pulsanti
	/** "Leggi" o "Ascolta": GET /api/files/{bookId}. */
	private boolean canRead;
	/** "Scarica": solo per i libri acquistati (RF-LIB-4). */
	private boolean canDownload;
	/** "Rinnova": solo negli ultimi giorni del noleggio (RF-RENT-8). */
	private boolean renewable;
}