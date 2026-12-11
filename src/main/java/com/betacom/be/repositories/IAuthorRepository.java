package com.betacom.be.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.models.Author;

public interface IAuthorRepository extends JpaRepository<Author, Long> {

	/** Elenco in ordine alfabetico (cognome, nome). */
	List<Author> findAllByOrderByLastNameAscFirstNameAsc();

	/**
	 * Ricerca per nome o cognome (contiene, senza distinguere maiuscole/minuscole).
	 * Con q null o vuoto restituisce tutti gli autori.
	 */
	@Query("""
			SELECT a FROM Author a
			WHERE :q IS NULL OR :q = ''
			   OR LOWER(a.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
			   OR LOWER(a.lastName)  LIKE LOWER(CONCAT('%', :q, '%'))
			ORDER BY a.lastName, a.firstName
			""")
	List<Author> search(@Param("q") String q);

	/** Scheda collegata a un account: serve per "i miei libri" e per la regola V6. */
	Optional<Author> findByUserId(Long userId);

	/** Un account puo' essere collegato a una sola scheda (UNIQUE su user_id). */
	boolean existsByUserId(Long userId);

	/**
	 * true se l'autore ha almeno un libro.
	 * Serve prima di eliminare una scheda: book_authors.author_id e' RESTRICT (§5.6).
	 */
	@Query("SELECT COUNT(b) > 0 FROM Book b JOIN b.authors a WHERE a.id = :authorId")
	boolean hasBooks(@Param("authorId") Long authorId);
}