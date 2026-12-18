package com.betacom.be.enums;

/** Ordinamenti ammessi nel catalogo (RF-CTLG-4). */
public enum CatalogSort {
	TITLE,       // titolo A-Z
	PRICE_ASC,   // prezzo di acquisto crescente
	PRICE_DESC,  // prezzo di acquisto decrescente
	NEWEST,      // data di pubblicazione, piu' recenti prima
	RATING       // valutazione media, migliori prima (senza recensioni in fondo)
}
