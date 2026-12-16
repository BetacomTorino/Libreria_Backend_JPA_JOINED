package com.betacom.be.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.models.Language;

public interface ILanguageRepository extends JpaRepository<Language, Long> {

	/** Elenco in ordine alfabetico: filtro del catalogo e select nel form del libro. */
	List<Language> findAllByOrderByLangAsc();

	/** Creazione: esiste gia' una lingua con questo nome (maiuscole/minuscole ignorate)? */
	boolean existsByLangIgnoreCase(String lang);

	/** Modifica: esiste un'ALTRA lingua con questo nome? */
	boolean existsByLangIgnoreCaseAndIdNot(String lang, Long id);

	/** true se almeno un libro usa la lingua: serve prima di eliminarla. */
	@Query("SELECT COUNT(b) > 0 FROM Book b WHERE b.language.id = :languageId")
	boolean hasBooks(@Param("languageId") Long languageId);
}