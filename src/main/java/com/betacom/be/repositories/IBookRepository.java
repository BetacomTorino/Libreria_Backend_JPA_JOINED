package com.betacom.be.repositories;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;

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
	 * RB-BOOK-7: true se il libro ha storico (ordini, noleggi o recensioni).
	 * Queste tabelle non hanno ON DELETE CASCADE: il database rifiuterebbe l'eliminazione.
	 * Le righe del carrello invece si cancellano da sole (CASCADE).
	 */
	@Query("""
			SELECT COUNT(b) > 0 FROM Book b
			WHERE b.id = :bookId
			  AND (EXISTS (SELECT oi FROM OrderItem oi WHERE oi.book = b)
			       OR EXISTS (SELECT r FROM Rental r WHERE r.book = b)
			       OR EXISTS (SELECT rv FROM Review rv WHERE rv.book = b))
			""")
	boolean hasHistory(@Param("bookId") Long bookId);

	/** true se un altro libro usa la stessa copertina (nel seed alcune sono condivise). */
	boolean existsByCoverPathAndIdNot(String coverPath, Long id);

	/** true se un altro libro usa lo stesso file. */
	boolean existsByFilePathAndIdNot(String filePath, Long id);

	/** RB-BOOK-1: ISBN unico. Versione per la creazione... */
	boolean existsByIsbn(String isbn);

	/** ...e per la modifica: si esclude il libro stesso. */
	boolean existsByIsbnAndIdNot(String isbn, Long id);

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

	/** Tutti i libri di una scheda autore, in qualsiasi stato (RF-BOOK-4). */
	Page<Book> findByAuthorsId(Long authorId, Pageable pageable);

	/** Libri in un certo stato, per esempio PENDING da approvare (RF-APPR-1). */
	Page<Book> findByStatus(BooksStatus status, Pageable pageable);

	/**
	 * Elenco di gestione dell'admin: tutti gli stati, filtri facoltativi.
	 * Stessa tecnica del catalogo: "(:x IS NULL OR ...)" spegne il filtro quando x e' null.
	 */
	@Query("""
			SELECT b FROM Book b
			WHERE (:status IS NULL OR b.status = :status)
			  AND (:format IS NULL OR b.format = :format)
			  AND (:q IS NULL
			       OR LOWER(b.title) LIKE :q
			       OR b.isbn LIKE :q
			       OR EXISTS (SELECT a FROM Author a
			                  WHERE a MEMBER OF b.authors
			                    AND LOWER(CONCAT(a.firstName, ' ', a.lastName)) LIKE :q))
			""")
	Page<Book> searchForAdmin(
			@Param("status") BooksStatus status,
			@Param("format") BookFormat format,
			@Param("q") String q,
			Pageable pageable);

	/** Numero di libri in un certo stato (statistiche). */
	long countByStatus(BooksStatus status);
}