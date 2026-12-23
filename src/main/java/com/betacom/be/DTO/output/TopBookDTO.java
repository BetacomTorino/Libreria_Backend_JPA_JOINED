package com.betacom.be.DTO.output;

import com.betacom.be.enums.BookFormat;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Una riga delle classifiche (RF-STAT-2).
 * Lo costruiscono direttamente le query dei repository con "SELECT new ...":
 * l'ordine dei campi deve essere lo stesso della query.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TopBookDTO {
	private Long bookId;
	private String title;
	private BookFormat format;
	private String coverPath;
	/** Copie vendute oppure numero di noleggi. */
	private Long total;
}