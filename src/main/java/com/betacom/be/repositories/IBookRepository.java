package com.betacom.be.repositories;

import java.awt.print.Book;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IBookRepository extends JpaRepository<Book, Long>{
	@Query (name ="book.decreaseAvailableCopies")
	Integer decreaseAvailableCopies(
			@Param("id") Long id, 
			@Param("qty")int qty
			);
	@Query (name ="book.increaseAvailableCopies")
	Integer increaseAvailableCopies(
			@Param("id") Long id, 
			@Param("qty")int qty
			);
}
