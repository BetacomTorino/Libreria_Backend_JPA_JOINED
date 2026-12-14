package com.betacom.be.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}