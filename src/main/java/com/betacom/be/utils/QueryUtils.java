package com.betacom.be.utils;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * Piccoli aiuti per le ricerche, comuni a piu' service
 * (catalogo, gestione libri, ...). Classe di sole funzioni statiche.
 */
public final class QueryUtils {

	public static final int DEFAULT_PAGE_SIZE = 12;
	public static final int MAX_PAGE_SIZE = 50;

	private QueryUtils() {
	}

	/**
	 * Pagina e dimensione: valori sbagliati si correggono invece di dare errore.
	 * page null o negativa -> 0; size null o minore di 1 -> 12; size oltre 50 -> 50.
	 */
	public static PageRequest pageOf(Integer page, Integer size, Sort sort) {
		int p = (page == null || page < 0) ? 0 : page;
		int s = (size == null || size < 1) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
		return PageRequest.of(p, s, sort);
	}

	/** "  Eco " -> "%eco%"; testo vuoto -> null (nessun filtro). */
	public static String likePattern(String q) {
		if (q == null || q.isBlank()) {
			return null;
		}
		return "%" + q.trim().toLowerCase() + "%";
	}
}