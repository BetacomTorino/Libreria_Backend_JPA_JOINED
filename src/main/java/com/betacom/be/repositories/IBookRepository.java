package com.betacom.be.repositories;

import java.awt.print.Book;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IBookRepository extends JpaRepository<Book, Long>{

}
