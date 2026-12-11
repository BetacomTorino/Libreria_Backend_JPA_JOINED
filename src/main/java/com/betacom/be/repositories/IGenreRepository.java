package com.betacom.be.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.models.Genre;

public interface IGenreRepository extends JpaRepository<Genre, Long> {

	/** Elenco in ordine alfabetico: filtro del catalogo e select nel form del libro. */
	List<Genre> findAllByOrderByNameAsc();

	/** Creazione: esiste gia' un genere con questo nome (maiuscole/minuscole ignorate)? */
	boolean existsByNameIgnoreCase(String name);

	/** Modifica: esiste un ALTRO genere con questo nome? */
	boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

	/** true se almeno un libro usa il genere: serve prima di eliminarlo. */
	@Query("SELECT COUNT(b) > 0 FROM Book b JOIN b.genres g WHERE g.id = :genreId")
	boolean hasBooks(@Param("genreId") Long genreId);
}
