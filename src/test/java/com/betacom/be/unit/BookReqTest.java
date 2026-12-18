package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.betacom.be.DTO.input.BookReq;
import com.betacom.be.enums.BookFormat;

/** Unit test della regola di coerenza dei campi per formato in BookReq (isFormatConsistent). */
class BookReqTest {

	private BookReq book(BookFormat format, Integer pageCount, Integer durationMinutes, Integer availableCopies) {
		BookReq r = new BookReq();
		r.setFormat(format);
		r.setPageCount(pageCount);
		r.setDurationMinutes(durationMinutes);
		r.setAvailableCopies(availableCopies);
		return r;
	}

	@Test
	void formatNull_isConsistent_true() {
		// il formato mancante lo segnala @NotNull: qui non deve dare NPE
		assertTrue(book(null, null, null, null).isFormatConsistent());
	}

	/* ---------- PHYSICAL: pageCount + availableCopies, niente durata ---------- */

	@Test
	void physical_valid_true() {
		assertTrue(book(BookFormat.PHYSICAL, 200, null, 3).isFormatConsistent());
	}

	@Test
	void physical_missingPageCount_false() {
		assertFalse(book(BookFormat.PHYSICAL, null, null, 3).isFormatConsistent());
	}

	@Test
	void physical_missingCopies_false() {
		assertFalse(book(BookFormat.PHYSICAL, 200, null, null).isFormatConsistent());
	}

	@Test
	void physical_withDuration_false() {
		assertFalse(book(BookFormat.PHYSICAL, 200, 60, 3).isFormatConsistent());
	}

	/* ---------- EBOOK: pageCount, niente copie ne' durata ---------- */

	@Test
	void ebook_valid_true() {
		assertTrue(book(BookFormat.EBOOK, 200, null, null).isFormatConsistent());
	}

	@Test
	void ebook_withCopies_false() {
		assertFalse(book(BookFormat.EBOOK, 200, null, 3).isFormatConsistent());
	}

	@Test
	void ebook_missingPageCount_false() {
		assertFalse(book(BookFormat.EBOOK, null, null, null).isFormatConsistent());
	}

	@Test
	void ebook_withDuration_false() {
		assertFalse(book(BookFormat.EBOOK, 200, 60, null).isFormatConsistent());
	}

	/* ---------- AUDIOBOOK: durata, niente pagine ne' copie ---------- */

	@Test
	void audiobook_valid_true() {
		assertTrue(book(BookFormat.AUDIOBOOK, null, 120, null).isFormatConsistent());
	}

	@Test
	void audiobook_missingDuration_false() {
		assertFalse(book(BookFormat.AUDIOBOOK, null, null, null).isFormatConsistent());
	}

	@Test
	void audiobook_withPageCount_false() {
		assertFalse(book(BookFormat.AUDIOBOOK, 200, 120, null).isFormatConsistent());
	}

	@Test
	void audiobook_withCopies_false() {
		assertFalse(book(BookFormat.AUDIOBOOK, null, 120, 3).isFormatConsistent());
	}
}
