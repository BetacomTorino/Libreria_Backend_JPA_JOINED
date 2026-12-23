package com.betacom.be.mapper;

import java.util.Comparator;

import com.betacom.be.DTO.output.LibraryItemDTO;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;

/** Da chiamare dentro un metodo @Transactional: gli autori del libro sono LAZY. */
public final class LibraryMap {

	private LibraryMap() {}

	/** Solo i dati del libro: acquisto e noleggio li aggiunge LibraryImpl. */
	public static LibraryItemDTO buildLibraryItemDTO(Book book) {
		return LibraryItemDTO.builder()
				.bookId(book.getId())
				.title(book.getTitle())
				.authors(book.getAuthors().stream()
						.sorted(Comparator.comparing(Author::getLastName).thenComparing(Author::getFirstName))
						.map(a -> a.getFirstName() + " " + a.getLastName())
						.toList())
				.coverPath(book.getCoverPath())
				.format(book.getFormat())
				.build();
	}
}
