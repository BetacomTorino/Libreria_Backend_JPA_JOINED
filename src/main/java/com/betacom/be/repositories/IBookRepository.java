package com.betacom.be.repositories;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.enums.BookFormat;

import com.betacom.be.models.Book;

public interface IBookRepository extends JpaRepository<Book, Long> {

	@Modifying
	@Query(name = "Book.decreaseAvailableCopies")
	Integer decreaseAvailableCopies(
			@Param("id") Long id,
			@Param("qty") int qty
			);

	@Modifying
	@Query(name = "Book.increaseAvailableCopies")
	Integer increaseAvailableCopies(
			@Param("id") Long id,
			@Param("qty") int qty
			);

	boolean existsByIdAndAuthorsUserId(Long bookId, Long userId);

	/**
	 * Catalogo pubblico (RB-BOOK-2: solo APPROVED) con filtri facoltativi:
	 * ogni condizione "(:x IS NULL OR ...)" si spegne da sola quando il parametro e' null.
	 * Autori e generi si controllano con EXISTS per non duplicare i libri nel risultato.
	 * L'ordinamento arriva dal Pageable.
	 */
	@Query("""
			SELECT b FROM Book b
			WHERE b.status = com.betacom.be.enums.BooksStatus.APPROVED
			  AND (:q IS NULL
			       OR LOWER(b.title) LIKE :q
			       OR b.isbn LIKE :q
			       OR EXISTS (SELECT a FROM Author a
			                  WHERE a MEMBER OF b.authors
			                    AND LOWER(CONCAT(a.firstName, ' ', a.lastName)) LIKE :q))
			  AND (:format IS NULL OR b.format = :format)
			  AND (:categoryId IS NULL OR b.category.id = :categoryId)
			  AND (:languageId IS NULL OR b.language.id = :languageId)
			  AND (:genreId IS NULL OR EXISTS (SELECT g FROM Genre g
			                                   WHERE g MEMBER OF b.genres AND g.id = :genreId))
			  AND (:minPrice IS NULL OR b.purchasePrice >= :minPrice)
			  AND (:maxPrice IS NULL OR b.purchasePrice <= :maxPrice)
			  AND (:onlyAvailable = false
			       OR b.format <> com.betacom.be.enums.BookFormat.PHYSICAL
			       OR b.availableCopies > 0)
			""")
	Page<Book> searchCatalog(
			@Param("q") String q,
			@Param("format") BookFormat format,
			@Param("categoryId") Long categoryId,
			@Param("languageId") Long languageId,
			@Param("genreId") Long genreId,
			@Param("minPrice") BigDecimal minPrice,
			@Param("maxPrice") BigDecimal maxPrice,
			@Param("onlyAvailable") boolean onlyAvailable,
			Pageable pageable);

	/**
	 * Libri APPROVED di un autore, per la sua pagina pubblica (RF-APROF-5).
	 * JOIN e non EXISTS: ogni libro compare una sola volta per lo stesso autore,
	 * quindi non ci sono righe doppie.
	 */
	@Query("""
			SELECT b FROM Book b JOIN b.authors a
			WHERE a.id = :authorId
			  AND b.status = com.betacom.be.enums.BooksStatus.APPROVED
			""")
	Page<Book> findApprovedByAuthorId(@Param("authorId") Long authorId, Pageable pageable);
}