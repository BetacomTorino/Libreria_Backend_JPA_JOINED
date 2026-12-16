package com.betacom.be.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.models.Category;

public interface ICategoryRepository extends JpaRepository<Category, Long> {

	/** Elenco in ordine alfabetico: filtro del catalogo e select nel form del libro. */
	List<Category> findAllByOrderByNameAsc();

	/** Creazione: esiste gia' una categoria con questo nome (maiuscole/minuscole ignorate)? */
	boolean existsByNameIgnoreCase(String name);

	/** Modifica: esiste un'ALTRA categoria con questo nome? */
	boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

	/** true se almeno un libro usa la categoria: serve prima di eliminarla. */
	@Query("SELECT COUNT(b) > 0 FROM Book b WHERE b.category.id = :categoryId")
	boolean hasBooks(@Param("categoryId") Long categoryId);
}