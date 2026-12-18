package com.betacom.be.DTO.input;

import java.math.BigDecimal;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.CatalogSort;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Parametri di ricerca del catalogo (RF-CTLG-2, 3, 4).
 * Arrivano dalla query string (?q=...&format=EBOOK&page=0): ogni campo e' facoltativo,
 * null = nessun filtro.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class CatalogFilterReq {

	/** Testo cercato in titolo, ISBN e nome/cognome degli autori. */
	private String q;

	private BookFormat format;
	private Long categoryId;
	private Long genreId;
	private Long languageId;

	/** Fascia di prezzo di acquisto. */
	private BigDecimal minPrice;
	private BigDecimal maxPrice;

	/** true = solo libri acquistabili (fisici con copie, oppure digitali). */
	private Boolean onlyAvailable;

	private CatalogSort sort;

	/** Pagina, da 0. */
	private Integer page;
	/** Libri per pagina (massimo 50). */
	private Integer size;
}
