package com.betacom.be.services.implementations;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.jpa.domain.JpaSort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.CatalogFilterReq;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.CatalogSort;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.BookMap;
import com.betacom.be.models.Book;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.IReviewRepository;
import com.betacom.be.repositories.IReviewRepository.RatingStats;
import com.betacom.be.services.interfaces.ICatalogServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Catalogo pubblico (solo letture).
 * Le relazioni di Book sono LAZY: ogni metodo che usa BookMap deve stare
 * dentro una transazione (open-in-view e' disattivato).
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class CatalogImpl implements ICatalogServices {

	private final IBookRepository bookRep;
	private final IReviewRepository reviewRep;
	private final IAuthorRepository authorRep;

	private static final int DEFAULT_PAGE_SIZE = 12;
	private static final int MAX_PAGE_SIZE = 50;

	@Transactional(readOnly = true)
	@Override
	public Page<BookDTO> search(CatalogFilterReq f) {
		log.debug("search {}", f);

		PageRequest pageable = buildPageable(f.getPage(), f.getSize(), f.getSort());

		Page<Book> books = bookRep.searchCatalog(
				toLikePattern(f.getQ()),
				f.getFormat(),
				f.getCategoryId(),
				f.getLanguageId(),
				f.getGenreId(),
				f.getMinPrice(),
				f.getMaxPrice(),
				Boolean.TRUE.equals(f.getOnlyAvailable()),
				pageable);

		// Page.map trasforma ogni Book in BookDTO e tiene i dati di paginazione
		Page<BookDTO> result = books.map(b -> BookMap.buildBookDTO(b));
		fillRatings(result.getContent());
		return result;
	}

	@Transactional(readOnly = true)
	@Override
	public BookDTO getDetail(Long bookId, Long userId, boolean admin) {
		log.debug("getDetail bookId={} userId={} admin={}", bookId, userId, admin);

		Book book = bookRep.findById(bookId)
				.orElseThrow(() -> LibreriaException.notFound("book_not_found"));

		// RB-BOOK-2: i libri non APPROVED li vedono solo l'admin e gli autori collegati.
		// Il cortocircuito di && fa partire la query sugli autori solo quando serve.
		if (book.getStatus() != BooksStatus.APPROVED
				&& !admin
				&& !(userId != null && bookRep.existsByIdAndAuthorsUserId(bookId, userId))) {
			// 404 e non 403: non riveliamo che esiste un libro non pubblicato
			throw LibreriaException.notFound("book_not_found");
		}

		// Se il libro non e' APPROVED e siamo arrivati qui, chi guarda e' admin o autore:
		// puo' vedere anche il motivo dell'eventuale rifiuto.
		BookDTO dto = BookMap.buildBookDTO(book, book.getStatus() != BooksStatus.APPROVED);

		fillRatings(List.of(dto));
		return dto;
	}

	@Transactional(readOnly = true)
	@Override
	public Page<BookDTO> getAuthorBooks(Long authorId, CatalogSort sort, Integer page, Integer size) {
		log.debug("getAuthorBooks authorId={} sort={} page={} size={}", authorId, sort, page, size);

		// Autore inesistente: 404. Un autore che esiste ma non ha libri approvati
		// invece da' una pagina vuota (la sua scheda si vede comunque).
		if (!authorRep.existsById(authorId)) {
			throw LibreriaException.notFound("author_not_found");
		}

		Page<Book> books = bookRep.findApprovedByAuthorId(authorId, buildPageable(page, size, sort));

		Page<BookDTO> result = books.map(b -> BookMap.buildBookDTO(b));
		fillRatings(result.getContent());
		return result;
	}

	/**
	 * Dati derivati (RF-CTLG-5, RF-REV-2): media e numero di recensioni.
	 * Una sola query per tutti i libri della lista, invece di due query per libro.
	 * Libro senza recensioni: media null (non 0, sembrerebbe votato male) e conteggio 0.
	 */
	private void fillRatings(List<BookDTO> dtos) {
		if (dtos.isEmpty()) {
			return;
		}
		List<Long> ids = dtos.stream().map(BookDTO::getId).toList();

		// bookId -> statistiche, per trovarle subito mentre scorriamo i DTO
		Map<Long, RatingStats> stats = reviewRep.findRatingStatsByBookIds(ids).stream()
				.collect(Collectors.toMap(RatingStats::getBookId, Function.identity()));

		for (BookDTO dto : dtos) {
			RatingStats s = stats.get(dto.getId());
			dto.setAverageRating(s == null ? null : s.getAverage());
			dto.setReviewCount(s == null ? 0L : s.getCount());
		}
	}

	/** Pagina e dimensione: valori sbagliati si correggono invece di dare errore. */
	private PageRequest buildPageable(Integer page, Integer size, CatalogSort sort) {
		int p = (page == null || page < 0) ? 0 : page;
		int s = (size == null || size < 1) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
		return PageRequest.of(p, s, buildSort(sort));
	}

	/** "  Eco " -> "%eco%"; testo vuoto -> null (nessun filtro). */
	private String toLikePattern(String q) {
		if (q == null || q.isBlank()) {
			return null;
		}
		return "%" + q.trim().toLowerCase() + "%";
	}

	/**
	 * Traduce l'ordinamento scelto in un Sort di Spring Data.
	 * Ogni ordinamento finisce con l'id: a parita' di valore l'ordine resta stabile
	 * e un libro non salta da una pagina all'altra.
	 */
	private Sort buildSort(CatalogSort sort) {
		if (sort == null) {
			sort = CatalogSort.TITLE;
		}
		Sort byId = Sort.by(Direction.ASC, "id");
		return switch (sort) {
			case TITLE -> Sort.by(Direction.ASC, "title").and(byId);
			case PRICE_ASC -> Sort.by(Direction.ASC, "purchasePrice").and(byId);
			case PRICE_DESC -> Sort.by(Direction.DESC, "purchasePrice").and(byId);
			case NEWEST -> Sort.by(Direction.DESC, "publicationDate").and(byId);
			// la media non e' una colonna: si ordina con una sottoquery sulle recensioni.
			// JpaSort.unsafe permette di scrivere un'espressione invece di un nome di campo.
			case RATING -> JpaSort.unsafe(Direction.DESC,
					"COALESCE((SELECT AVG(r.rating) FROM Review r WHERE r.book = b), 0)").and(byId);
		};
	}
}