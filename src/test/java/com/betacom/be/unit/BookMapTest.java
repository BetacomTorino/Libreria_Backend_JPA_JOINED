package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.mapper.BookMap;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Category;
import com.betacom.be.models.Genre;
import com.betacom.be.models.Language;

/** Unit test del mapper BookMap (funzione pura, nessun contesto Spring). */
class BookMapTest {

	private Author author(long id, String first, String last) {
		Author a = new Author();
		a.setId(id);
		a.setFirstName(first);
		a.setLastName(last);
		a.setPhotoPath("/foto/" + id + ".jpg");
		return a;
	}

	private Genre genre(long id, String name) {
		Genre g = new Genre();
		g.setId(id);
		g.setName(name);
		return g;
	}

	private Book physicalBook() {
		Language lang = new Language();
		lang.setId(1L);
		lang.setLang("Italiano");

		Category cat = new Category();
		cat.setId(2L);
		cat.setName("Narrativa");

		Book b = new Book();
		b.setId(10L);
		b.setIsbn("9788800000001");
		b.setTitle("Il nome della rosa");
		b.setDescription("Un giallo medievale");
		b.setFormat(BookFormat.PHYSICAL);
		b.setStatus(BooksStatus.APPROVED);
		b.setLanguage(lang);
		b.setCategory(cat);
		b.setPublisher("Bompiani");
		b.setPublicationDate(LocalDate.of(1980, 1, 1));
		b.setPurchasePrice(new BigDecimal("22.00"));
		b.setRentalPrice(new BigDecimal("4.00"));
		b.setCoverPath("/cover/10.jpg");
		b.setRejectionReason("motivo riservato");
		b.setCreatedAt(Instant.parse("2024-01-01T10:00:00Z"));
		b.setPageCount(500);
		b.setAvailableCopies(3);
		b.setFilePath(null);

		// inserisco in ordine NON alfabetico: il mapper deve riordinarli
		Set<Author> authors = new LinkedHashSet<>();
		authors.add(author(1L, "Mario", "Rossi"));
		authors.add(author(2L, "Luca", "Bianchi"));
		b.setAuthors(authors);

		Set<Genre> genres = new LinkedHashSet<>();
		genres.add(genre(1L, "Giallo"));
		genres.add(genre(2L, "Avventura"));
		b.setGenres(genres);
		return b;
	}

	@Test
	void buildBookDTO_mapsAllFields_sortsAuthorsAndGenres() {
		BookDTO dto = BookMap.buildBookDTO(physicalBook());

		assertEquals(10L, dto.getId());
		assertEquals("9788800000001", dto.getIsbn());
		assertEquals("Il nome della rosa", dto.getTitle());
		assertEquals(BookFormat.PHYSICAL, dto.getFormat());
		assertEquals(BooksStatus.APPROVED, dto.getStatus());
		assertEquals("Italiano", dto.getLanguage().getLang());
		assertEquals("Narrativa", dto.getCategory().getName());
		assertEquals(0, dto.getPurchasePrice().compareTo(new BigDecimal("22.00")));
		assertEquals(500, dto.getPageCount());

		// vista pubblica: niente motivo di rifiuto
		assertNull(dto.getRejectionReason());

		// autori ordinati per cognome: Bianchi prima di Rossi
		assertEquals(List.of("Bianchi", "Rossi"),
				dto.getAuthors().stream().map(a -> a.getLastName()).toList());
		// generi ordinati per nome: Avventura prima di Giallo
		assertEquals(List.of("Avventura", "Giallo"),
				dto.getGenres().stream().map(g -> g.getName()).toList());

		// fisico con copie > 0 -> disponibile; nessun file allegato
		assertTrue(dto.getAvailable());
		assertFalse(dto.getHasFile());
	}

	@Test
	void buildBookDTO_withRejectionReason_includesIt() {
		BookDTO dto = BookMap.buildBookDTO(physicalBook(), true);
		assertEquals("motivo riservato", dto.getRejectionReason());
	}

	@Test
	void isAvailable_physicalWithZeroCopies_isFalse() {
		Book b = physicalBook();
		b.setAvailableCopies(0);
		assertFalse(BookMap.buildBookDTO(b).getAvailable());
	}

	@Test
	void isAvailable_physicalWithNullCopies_isFalse() {
		Book b = physicalBook();
		b.setAvailableCopies(null);
		assertFalse(BookMap.buildBookDTO(b).getAvailable());
	}

	@Test
	void ebookWithFile_isAlwaysAvailable_andHasFileTrue() {
		Book b = physicalBook();
		b.setFormat(BookFormat.EBOOK);
		b.setAvailableCopies(null);
		b.setFilePath("/files/book.epub");

		BookDTO dto = BookMap.buildBookDTO(b);
		assertTrue(dto.getAvailable());
		assertTrue(dto.getHasFile());
	}

	@Test
	void buildBookDTO_list_variants() {
		List<BookDTO> publicList = BookMap.buildBookDTO(List.of(physicalBook()));
		assertEquals(1, publicList.size());
		assertNull(publicList.get(0).getRejectionReason());

		List<BookDTO> adminList = BookMap.buildBookDTO(List.of(physicalBook()), true);
		assertEquals("motivo riservato", adminList.get(0).getRejectionReason());
	}
}
