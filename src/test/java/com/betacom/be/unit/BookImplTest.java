package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import com.betacom.be.DTO.input.BookReq;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Category;
import com.betacom.be.models.Genre;
import com.betacom.be.models.Language;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICategoryRepository;
import com.betacom.be.repositories.IGenreRepository;
import com.betacom.be.repositories.ILanguageRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.implementations.BookImpl;

/** Unit test di BookImpl (Mockito). Gli upload (uploadCover/uploadContent) sono stub di Manuel: esclusi. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookImplTest {

	@Mock private IBookRepository bookRep;
	@Mock private IUserRepository userRep;
	@Mock private IAuthorRepository authorRep;
	@Mock private ICategoryRepository categoryRep;
	@Mock private ILanguageRepository languageRep;
	@Mock private IGenreRepository genreRep;
	@InjectMocks private BookImpl impl;

	@BeforeEach
	void happyCommonFields() {
		// applyCommonFields: category/language/generi/autori validi di default (i test *_notFound li sovrascrivono)
		when(categoryRep.findById(2L)).thenReturn(Optional.of(category()));
		when(languageRep.findById(1L)).thenReturn(Optional.of(language()));
		when(genreRep.findAllById(any())).thenAnswer(i -> {
			List<Genre> l = new ArrayList<>();
			for (Long id : (Iterable<Long>) i.getArgument(0)) l.add(genre(id));
			return l;
		});
		when(authorRep.findAllById(any())).thenAnswer(i -> {
			List<Author> l = new ArrayList<>();
			for (Long id : (Iterable<Long>) i.getArgument(0)) l.add(author(id));
			return l;
		});
	}

	/* ---------- helper ---------- */

	private User user(long id, UserRole role) {
		User u = new User();
		u.setId(id);
		u.setRole(role);
		return u;
	}

	private Author author(long id) {
		Author a = new Author();
		a.setId(id);
		a.setFirstName("A");
		a.setLastName("B");
		return a;
	}

	private Category category() {
		Category c = new Category();
		c.setId(2L);
		c.setName("Narrativa");
		return c;
	}

	private Language language() {
		Language l = new Language();
		l.setId(1L);
		l.setLang("Italiano");
		return l;
	}

	private Genre genre(long id) {
		Genre g = new Genre();
		g.setId(id);
		g.setName("G" + id);
		return g;
	}

	private BookReq req() {
		BookReq r = new BookReq();
		r.setId(1L);
		r.setIsbn("9788800000001");
		r.setTitle("  Titolo  ");
		r.setDescription("  desc  ");
		r.setFormat(BookFormat.PHYSICAL);
		r.setLanguageId(1L);
		r.setPublisher("  Editore  ");
		r.setPublicationDate(LocalDate.of(2024, 1, 1));
		r.setPurchasePrice(new BigDecimal("20.00"));
		r.setRentalPrice(new BigDecimal("5.00"));
		r.setCategoryId(2L);
		r.setPageCount(100);
		r.setAvailableCopies(3);
		r.setAuthorIds(new HashSet<>(Set.of(10L)));
		r.setGenreIds(new HashSet<>(Set.of(20L)));
		return r;
	}

	private Book book(long id, BooksStatus status, BookFormat format) {
		Book b = new Book();
		b.setId(id);
		b.setIsbn("978" + id);
		b.setTitle("T");
		b.setDescription("d");
		b.setFormat(format);
		b.setStatus(status);
		b.setPublisher("Ed");
		b.setPublicationDate(LocalDate.of(2024, 1, 1));
		b.setPurchasePrice(new BigDecimal("20.00"));
		b.setRentalPrice(new BigDecimal("5.00"));
		b.setCreatedAt(Instant.now());
		b.setAvailableCopies(format == BookFormat.PHYSICAL ? 2 : null);
		b.setCategory(category());
		b.setLanguage(language());
		return b;
	}

	private LibreriaException expect(org.junit.jupiter.api.function.Executable e) {
		return assertThrows(LibreriaException.class, e);
	}

	/* ===================== create ===================== */

	@Test
	void create_asAdmin_isApproved() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.existsByIsbn(anyIsbn())).thenReturn(false);

		BookDTO dto = impl.create(req(), 99L);
		assertEquals(BooksStatus.APPROVED, dto.getStatus());
		assertEquals("Titolo", dto.getTitle()); // trim
		verify(bookRep).save(any(Book.class));
	}

	@Test
	void create_asAuthor_isDraft_andAddsOwnAuthorCard() {
		when(userRep.findById(5L)).thenReturn(Optional.of(user(5L, UserRole.USER)));
		when(bookRep.existsByIsbn(anyIsbn())).thenReturn(false);
		when(authorRep.findByUserId(5L)).thenReturn(Optional.of(author(10L)));

		BookDTO dto = impl.create(req(), 5L);
		assertEquals(BooksStatus.DRAFT, dto.getStatus());
	}

	@Test
	void create_isbnExists_conflict() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.existsByIsbn(anyIsbn())).thenReturn(true);
		assertEquals("book_isbn_exists", expect(() -> impl.create(req(), 99L)).getCode());
	}

	@Test
	void create_userNotFound_404() {
		when(userRep.findById(99L)).thenReturn(Optional.empty());
		assertEquals("user_not_found", expect(() -> impl.create(req(), 99L)).getCode());
	}

	@Test
	void create_categoryNotFound_404() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.existsByIsbn(anyIsbn())).thenReturn(false);
		when(categoryRep.findById(2L)).thenReturn(Optional.empty());
		assertEquals("category_not_found", expect(() -> impl.create(req(), 99L)).getCode());
	}

	@Test
	void create_genreMismatch_404() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.existsByIsbn(anyIsbn())).thenReturn(false);
		doReturn(List.of()).when(genreRep).findAllById(any()); // ne trova meno di quelli richiesti
		assertEquals("genre_not_found", expect(() -> impl.create(req(), 99L)).getCode());
	}

	@Test
	void create_authorMismatch_404() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.existsByIsbn(anyIsbn())).thenReturn(false);
		doReturn(List.of()).when(authorRep).findAllById(any()); // id autore inesistente
		assertEquals("author_not_found", expect(() -> impl.create(req(), 99L)).getCode());
	}

	/* ===================== update ===================== */

	@Test
	void update_asAdmin_statusUnchanged() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.APPROVED, BookFormat.PHYSICAL)));
		when(bookRep.existsByIsbnAndIdNot(anyIsbn(), org.mockito.ArgumentMatchers.eq(1L))).thenReturn(false);

		BookDTO dto = impl.update(req(), 99L);
		assertEquals(BooksStatus.APPROVED, dto.getStatus()); // admin non cambia lo stato
	}

	@Test
	void update_asAuthor_approvedBecomesPending() {
		when(userRep.findById(5L)).thenReturn(Optional.of(user(5L, UserRole.USER)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.APPROVED, BookFormat.PHYSICAL)));
		when(bookRep.existsByIdAndAuthorsUserId(1L, 5L)).thenReturn(true);
		when(authorRep.findByUserId(5L)).thenReturn(Optional.of(author(10L)));
		when(bookRep.existsByIsbnAndIdNot(anyIsbn(), org.mockito.ArgumentMatchers.eq(1L))).thenReturn(false);

		BookDTO dto = impl.update(req(), 5L);
		assertEquals(BooksStatus.PENDING, dto.getStatus()); // RF-BOOK-6
	}

	@Test
	void update_asAuthor_withdrawn_conflict() {
		when(userRep.findById(5L)).thenReturn(Optional.of(user(5L, UserRole.USER)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.WITHDRAWN, BookFormat.PHYSICAL)));
		when(bookRep.existsByIdAndAuthorsUserId(1L, 5L)).thenReturn(true);
		assertEquals("book_withdrawn", expect(() -> impl.update(req(), 5L)).getCode());
	}

	@Test
	void update_formatChangeWithFile_locked() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		Book b = book(1L, BooksStatus.APPROVED, BookFormat.EBOOK);
		b.setFilePath("/files/x.epub"); // file gia' presente
		when(bookRep.findById(1L)).thenReturn(Optional.of(b));
		when(bookRep.existsByIsbnAndIdNot(anyIsbn(), org.mockito.ArgumentMatchers.eq(1L))).thenReturn(false);

		BookReq r = req();
		r.setFormat(BookFormat.PHYSICAL); // cambio formato
		assertEquals("book_format_locked", expect(() -> impl.update(r, 99L)).getCode());
	}

	@Test
	void update_isbnConflict_409() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.APPROVED, BookFormat.PHYSICAL)));
		when(bookRep.existsByIsbnAndIdNot(anyIsbn(), org.mockito.ArgumentMatchers.eq(1L))).thenReturn(true);
		assertEquals("book_isbn_exists", expect(() -> impl.update(req(), 99L)).getCode());
	}

	@Test
	void update_asAuthor_notLinked_404() {
		when(userRep.findById(5L)).thenReturn(Optional.of(user(5L, UserRole.USER)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.DRAFT, BookFormat.PHYSICAL)));
		when(bookRep.existsByIdAndAuthorsUserId(1L, 5L)).thenReturn(false);
		assertEquals("book_not_found", expect(() -> impl.update(req(), 5L)).getCode());
	}

	/* ===================== submit ===================== */

	@Test
	void submit_notSubmittable_conflict() {
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.APPROVED, BookFormat.PHYSICAL)));
		when(bookRep.existsByIdAndAuthorsUserId(1L, 5L)).thenReturn(true);
		assertEquals("book_not_submittable", expect(() -> impl.submit(1L, 5L)).getCode());
	}

	@Test
	void submit_ebookFileMissing_conflict() {
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.DRAFT, BookFormat.EBOOK)));
		when(bookRep.existsByIdAndAuthorsUserId(1L, 5L)).thenReturn(true);
		assertEquals("book_file_missing", expect(() -> impl.submit(1L, 5L)).getCode());
	}

	@Test
	void submit_success_becomesPending() {
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.DRAFT, BookFormat.PHYSICAL)));
		when(bookRep.existsByIdAndAuthorsUserId(1L, 5L)).thenReturn(true);
		assertEquals(BooksStatus.PENDING, impl.submit(1L, 5L).getStatus());
	}

	/* ===================== approve / reject ===================== */

	@Test
	void approve_notPending_conflict() {
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.DRAFT, BookFormat.PHYSICAL)));
		assertEquals("book_not_pending", expect(() -> impl.approve(1L)).getCode());
	}

	@Test
	void approve_success() {
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.PENDING, BookFormat.PHYSICAL)));
		assertEquals(BooksStatus.APPROVED, impl.approve(1L).getStatus());
	}

	@Test
	void reject_notPending_conflict() {
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.APPROVED, BookFormat.PHYSICAL)));
		assertEquals("book_not_pending", expect(() -> impl.reject(1L, "no")).getCode());
	}

	@Test
	void reject_success_setsReason() {
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.PENDING, BookFormat.PHYSICAL)));
		BookDTO dto = impl.reject(1L, "  non conforme  ");
		assertEquals(BooksStatus.REJECTED, dto.getStatus());
		assertEquals("non conforme", dto.getRejectionReason());
	}

	/* ===================== withdraw ===================== */

	@Test
	void withdraw_notApproved_conflict() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.DRAFT, BookFormat.PHYSICAL)));
		assertEquals("book_not_approved", expect(() -> impl.withdraw(1L, 99L)).getCode());
	}

	@Test
	void withdraw_success_admin() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.APPROVED, BookFormat.PHYSICAL)));
		assertEquals(BooksStatus.WITHDRAWN, impl.withdraw(1L, 99L).getStatus());
	}

	/* ===================== delete ===================== */

	@Test
	void delete_notDeletable_conflict() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.APPROVED, BookFormat.PHYSICAL)));
		assertEquals("book_not_deletable", expect(() -> impl.delete(1L, 99L)).getCode());
	}

	@Test
	void delete_hasHistory_conflict() {
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.REJECTED, BookFormat.PHYSICAL)));
		when(bookRep.hasHistory(1L)).thenReturn(true);
		assertEquals("book_has_history", expect(() -> impl.delete(1L, 99L)).getCode());
	}

	@Test
	void delete_success() {
		Book b = book(1L, BooksStatus.DRAFT, BookFormat.PHYSICAL);
		when(userRep.findById(99L)).thenReturn(Optional.of(user(99L, UserRole.ADMIN)));
		when(bookRep.findById(1L)).thenReturn(Optional.of(b));
		when(bookRep.hasHistory(1L)).thenReturn(false);
		impl.delete(1L, 99L);
		verify(bookRep).delete(b);
	}

	/* ===================== updateStock ===================== */

	@Test
	void updateStock_notPhysical_conflict() {
		when(bookRep.findById(1L)).thenReturn(Optional.of(book(1L, BooksStatus.APPROVED, BookFormat.EBOOK)));
		assertEquals("book_not_physical", expect(() -> impl.updateStock(1L, 5)).getCode());
	}

	@Test
	void updateStock_success() {
		Book b = book(1L, BooksStatus.APPROVED, BookFormat.PHYSICAL);
		when(bookRep.findById(1L)).thenReturn(Optional.of(b));
		assertEquals(5, impl.updateStock(1L, 5).getAvailableCopies());
	}

	/* ===================== elenchi ===================== */

	@Test
	void listMine_authorNotFound_404() {
		when(authorRep.findByUserId(5L)).thenReturn(Optional.empty());
		assertEquals("author_not_found", expect(() -> impl.listMine(5L, 0, 12)).getCode());
	}

	@Test
	void listMine_success() {
		when(authorRep.findByUserId(5L)).thenReturn(Optional.of(author(10L)));
		Page<Book> page = new PageImpl<>(List.of(book(1L, BooksStatus.DRAFT, BookFormat.PHYSICAL)));
		when(bookRep.findByAuthorsId(org.mockito.ArgumentMatchers.eq(10L), any())).thenReturn(page);
		assertEquals(1, impl.listMine(5L, null, null).getTotalElements());
	}

	@Test
	void listPending_success() {
		Page<Book> page = new PageImpl<>(List.of(book(1L, BooksStatus.PENDING, BookFormat.PHYSICAL)));
		when(bookRep.findByStatus(org.mockito.ArgumentMatchers.eq(BooksStatus.PENDING), any())).thenReturn(page);
		assertEquals(1, impl.listPending(0, 12).getTotalElements());
	}

	@Test
	void listForAdmin_success() {
		Page<Book> page = new PageImpl<>(List.of(book(1L, BooksStatus.REJECTED, BookFormat.EBOOK)));
		when(bookRep.searchForAdmin(any(), any(), any(), any())).thenReturn(page);
		assertEquals(1, impl.listForAdmin(BooksStatus.REJECTED, BookFormat.EBOOK, "eco", 0, 12).getTotalElements());
	}

	/* utilita' per leggibilita' dei matcher sull'isbn */
	private String anyIsbn() {
		return org.mockito.ArgumentMatchers.anyString();
	}
}
