package com.betacom.be.mapper;

import java.util.Comparator;
import java.util.List;

import com.betacom.be.DTO.output.AuthorDTO;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.DTO.output.CategoryDTO;
import com.betacom.be.DTO.output.GenreDTO;
import com.betacom.be.DTO.output.LanguageDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Genre;

/**
 * Da chiamare DENTRO un metodo @Transactional del service: language, category,
 * authors e genres sono LAZY e con spring.jpa.open-in-view=false fuori dalla
 * transazione darebbero LazyInitializationException.
 */

public final class BookMap {
	
	private BookMap() {}

	/** Vista pubblica (catalogo): senza motivo di rifiuto. */
	public static BookDTO buildBookDTO(Book book) {
		return buildBookDTO(book, false);
	}

	/** includeRejectionReason = true solo per l'autore del libro e per l'admin. */
	public static BookDTO buildBookDTO(Book book, boolean includeRejectionReason) {
		return BookDTO.builder()
				.id(book.getId())
				.isbn(book.getIsbn())
				.title(book.getTitle())
				.description(book.getDescription())
				.format(book.getFormat())
				.status(book.getStatus())
				.language(LanguageDTO.builder()
						.id(book.getLanguage().getId())
						.lang(book.getLanguage().getLang())
						.build())
				.publisher(book.getPublisher())
				.publicationDate(book.getPublicationDate())
				.purchasePrice(book.getPurchasePrice())
				.rentalPrice(book.getRentalPrice())
				.coverPath(book.getCoverPath())
				.rejectionReason(includeRejectionReason ? book.getRejectionReason() : null)
				.createdAt(book.getCreatedAt())
				.category(CategoryDTO.builder()
						.id(book.getCategory().getId())
						.name(book.getCategory().getName())
						.build())
				.pageCount(book.getPageCount())
				.durationMinutes(book.getDurationMinutes())
				.availableCopies(book.getAvailableCopies())
				.available(isAvailable(book))
				.hasFile(book.getFilePath() != null)
				.authors(book.getAuthors().stream()
						.sorted(Comparator.comparing(Author::getLastName).thenComparing(Author::getFirstName))
						.map(a -> AuthorDTO.builder()
								.id(a.getId())
								.firstName(a.getFirstName())
								.lastName(a.getLastName())
								.photoPath(a.getPhotoPath())
								.build())
						.toList())
				.genres(book.getGenres().stream()
						.sorted(Comparator.comparing(Genre::getName))
						.map(g -> GenreDTO.builder()
								.id(g.getId())
								.name(g.getName())
								.build())
						.toList())
				.build();
	}
	
	public static List<BookDTO> buildBookDTO(List<Book> books) {
		return books.stream()
				.map(book -> buildBookDTO(book, false))
				.toList();
	}
	
	public static List<BookDTO> buildBookDTO(List<Book> books, boolean includeRejectionReason) {
		return books.stream()
				.map(book -> buildBookDTO(book, includeRejectionReason))
				.toList();
	}

	private static boolean isAvailable(Book book) {
		if (book.getFormat() != BookFormat.PHYSICAL) {
			return true;
		}
		return book.getAvailableCopies() != null && book.getAvailableCopies() > 0;
	}
}
