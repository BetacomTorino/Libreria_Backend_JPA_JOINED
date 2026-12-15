package com.betacom.be.exceptions;

/** Traduce un codice di errore nel testo per l'utente, nella lingua configurata (proprieta' "lang"). */
public interface ISystemMessageServices {

	/** Il testo del messaggio; se non esiste restituisce il codice stesso. */
	String get(String code);
}