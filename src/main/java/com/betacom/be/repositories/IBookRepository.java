package com.betacom.be.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
<<<<<<< HEAD
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.betacom.be.models.Book;

public interface IBookRepository extends JpaRepository<Book, Long>{
	@Modifying
	@Query (name ="Book.decreaseAvailableCopies")
	
=======
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IBookRepository extends JpaRepository<Book, Long>{
	@Query (name ="book.decreaseAvailableCopies")
>>>>>>> e7fca5244a76f8e8615935457b39476c4c332e1b
	Integer decreaseAvailableCopies(
			@Param("id") Long id, 
			@Param("qty")int qty
			);
<<<<<<< HEAD
	@Modifying
	@Query (name ="Book.increaseAvailableCopies")
=======
	@Query (name ="book.increaseAvailableCopies")
>>>>>>> e7fca5244a76f8e8615935457b39476c4c332e1b
	Integer increaseAvailableCopies(
			@Param("id") Long id, 
			@Param("qty")int qty
			);
}
