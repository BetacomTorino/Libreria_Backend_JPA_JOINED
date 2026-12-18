package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import com.betacom.be.DTO.input.CatalogFilterReq;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.CatalogSort;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Category;
import com.betacom.be.models.Genre;
import com.betacom.be.models.Language;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.IReviewRepository;
import com.betacom.be.repositories.IReviewRepository.RatingStats;
import com.betacom.be.services.implementations.CatalogImpl;

/** Unit test di CatalogImpl (catalogo pubblico, sola lettura). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CatalogImplTest {

	@Mock private IBookRepository bookRep;
	@Mock private IReviewRepository reviewRep;
	@Mock private IAuthorRepository authorRep;
	@InjectMocks private CatalogImpl impl;

	private Book book(long id, BooksStatus status) {
		Language lang = new Language();
		lang.setId(1L);
		lang.setLang("Italiano");
		Category cat = new Category();
		cat.setId(2L);
		cat.setName("Narrativa");

		Book b = new Book();
		b.setId(id);
		b.setIsbn("978880000" + id);
		b.setTitle("Libro " + id);
		b.setDescription("desc");
		b.setFormat(BookFormat.PHYSICAL);
		b.setStatus(status);
		b.setLanguage(lang);
		b.setCategory(cat);
		b.setPublisher("Ed");
		b.setPublicationDate(LocalDate.of(2024, 1, 1));
		b.setPurchasePrice(new BigDecimal("20.00"));
		b.setRentalPrice(new BigDecimal("5.00"));
		b.setCreatedAt(Instant.now());
		b.setAvailableCopies(2);
		Author a = new Author();
		a.setId(1L);
		a.setFirstName("Mario");
		a.setLastName("Rossi");
		b.getAuthors().add(a);
		Genre g = new Genre();
		g.setId(1L);
		g.setName("Giallo");
		b.getGenres().add(g);
		return b;
	}

	private CatalogFilterReq filter(String q, CatalogSort sort, Integer page, Integer size) {
		CatalogFilterReq f = new CatalogFilterReq();
		f.setQ(q);
		f.setSort(sort);
		f.setPage(page);
		f.setSize(size);
		f.setOnlyAvailable(Boolean.TRUE);
		return f;
	}

	private RatingStats stats(long bookId, Double avg, long count) {
		RatingStats s = mock(RatingStats.class);
		when(s.getBookId()).thenReturn(bookId);
		when(s.getAverage()).thenReturn(avg);
		when(s.getCount()).thenReturn(count);
		return s;
	}

	private void stubSearchReturns(Page<Book> page) {
		when(bookRep.searchCatalog(any(), any(), any(), any(), any(), any(), any(), anyBoolean(), any()))
				.thenReturn(page);
	}

	/* ---------- search: ordinamenti e correzione parametri ---------- */

	@Test
	void search_coversAllSorts_andPageableCorrections() {
		stubSearchReturns(new PageImpl<>(List.of()));

		// tutti gli ordinamenti + null (default TITLE)
		for (CatalogSort sort : CatalogSort.values()) {
			assertEquals(0, impl.search(filter("Eco", sort, 0, 12)).getTotalElements());
		}
		assertEquals(0, impl.search(filter(null, null, null, null)).getTotalElements());

		// correzioni: page negativa -> 0, size 0 -> default, size enorme -> max, q blank -> nessun filtro
		assertEquals(0, impl.search(filter("   ", CatalogSort.TITLE, -5, 0)).getTotalElements());
		assertEquals(0, impl.search(filter("x", CatalogSort.PRICE_ASC, 3, 999)).getTotalElements());
	}

	@Test
	void search_withResults_fillsRatings_presentAndMissing() {
		stubSearchReturns(new PageImpl<>(List.of(book(10L, BooksStatus.APPROVED), book(20L, BooksStatus.APPROVED))));
		// statistiche solo per il libro 10 (mock costruito prima del when esterno)
		RatingStats s10 = stats(10L, 4.5, 3L);
		when(reviewRep.findRatingStatsByBookIds(any())).thenReturn(List.of(s10));

		List<BookDTO> content = impl.search(filter(null, CatalogSort.RATING, 0, 12)).getContent();
		BookDTO b10 = content.stream().filter(d -> d.getId() == 10L).findFirst().orElseThrow();
		BookDTO b20 = content.stream().filter(d -> d.getId() == 20L).findFirst().orElseThrow();

		assertEquals(4.5, b10.getAverageRating());
		assertEquals(3L, b10.getReviewCount());
		assertNull(b20.getAverageRating());     // nessuna recensione -> media null
		assertEquals(0L, b20.getReviewCount());
	}

	/* ---------- getDetail ---------- */

	@Test
	void getDetail_notFound_404() {
		when(bookRep.findById(9L)).thenReturn(Optional.empty());
		LibreriaException ex = assertThrows(LibreriaException.class, () -> impl.getDetail(9L, null, false));
		assertEquals("book_not_found", ex.getCode());
	}

	@Test
	void getDetail_notApproved_anonymous_404() {
		when(bookRep.findById(9L)).thenReturn(Optional.of(book(9L, BooksStatus.PENDING)));
		assertThrows(LibreriaException.class, () -> impl.getDetail(9L, null, false));
	}

	@Test
	void getDetail_notApproved_admin_ok_withRejectionReason() {
		Book b = book(9L, BooksStatus.REJECTED);
		b.setRejectionReason("non conforme");
		when(bookRep.findById(9L)).thenReturn(Optional.of(b));
		when(reviewRep.findRatingStatsByBookIds(any())).thenReturn(List.of());

		BookDTO dto = impl.getDetail(9L, null, true);
		assertEquals(9L, dto.getId());
		assertEquals("non conforme", dto.getRejectionReason()); // admin vede il motivo
	}

	@Test
	void getDetail_approved_ok() {
		when(bookRep.findById(9L)).thenReturn(Optional.of(book(9L, BooksStatus.APPROVED)));
		RatingStats s9 = stats(9L, 5.0, 1L);
		when(reviewRep.findRatingStatsByBookIds(any())).thenReturn(List.of(s9));

		BookDTO dto = impl.getDetail(9L, 7L, false);
		assertEquals(5.0, dto.getAverageRating());
		assertNull(dto.getRejectionReason()); // libro approvato: motivo non incluso
	}

	@Test
	void getDetail_notApproved_linkedAuthor_ok() {
		when(bookRep.findById(9L)).thenReturn(Optional.of(book(9L, BooksStatus.PENDING)));
		when(bookRep.existsByIdAndAuthorsUserId(9L, 7L)).thenReturn(true); // l'utente e' autore del libro
		when(reviewRep.findRatingStatsByBookIds(any())).thenReturn(List.of());

		BookDTO dto = impl.getDetail(9L, 7L, false);
		assertEquals(9L, dto.getId());
	}

	/* ---------- getAuthorBooks ---------- */

	@Test
	void getAuthorBooks_authorNotFound_404() {
		when(authorRep.existsById(5L)).thenReturn(false);
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.getAuthorBooks(5L, CatalogSort.TITLE, 0, 12));
		assertEquals("author_not_found", ex.getCode());
	}

	@Test
	void getAuthorBooks_success_mapsAndFillsRatings() {
		when(authorRep.existsById(5L)).thenReturn(true);
		when(bookRep.findApprovedByAuthorId(anyLong(), any()))
				.thenReturn(new PageImpl<>(List.of(book(10L, BooksStatus.APPROVED))));
		RatingStats s10 = stats(10L, 3.0, 2L);
		when(reviewRep.findRatingStatsByBookIds(any())).thenReturn(List.of(s10));

		Page<BookDTO> out = impl.getAuthorBooks(5L, null, null, null);
		assertEquals(1, out.getTotalElements());
		assertTrue(out.getContent().get(0).getReviewCount() == 2L);
	}
}
