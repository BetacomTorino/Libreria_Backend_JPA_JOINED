package com.betacom.be.DTO.input;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

import com.betacom.be.enums.BookFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookReq {
	@NotNull(groups = ValidationGroup.Update.class, message = "Book_id_NotNull")
	private Long id;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_isbn_NotBlank")
	@Pattern(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, regexp = "\\d{13}", message = "Book_isbn_Pattern")
	private String isbn;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_title_NotBlank")
	@Size(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, max = 255, message = "Book_title_Size")
	private String title;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_description_NotBlank")
	private String description;

	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_format_NotNull")
	private BookFormat format;

	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_languageId_NotNull")
	private Long languageId;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_publisher_NotBlank")
	@Size(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, max = 150, message = "Book_publisher_Size")
	private String publisher;
	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_publicationDate_NotNull")
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	@DateTimeFormat(
			iso = ISO.DATE,
			fallbackPatterns = {"dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd"}
	)
	private LocalDate publicationDate;

	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_purchasePrice_NotNull")
	@PositiveOrZero(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_purchasePrice_PositiveOrZero")
	@Digits(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, integer = 8, fraction = 2, message = "Book_purchasePrice_Digits")
	private BigDecimal purchasePrice;

	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_rentalPrice_NotNull")
	@PositiveOrZero(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_rentalPrice_PositiveOrZero")
	@Digits(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, integer = 8, fraction = 2, message = "Book_rentalPrice_Digits")
	private BigDecimal rentalPrice;

	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_categoryId_NotNull")
	private Long categoryId;

	// PHYSICAL e EBOOK
	@Positive(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_pageCount_Positive")
	private Integer pageCount;

	// solo AUDIOBOOK
	@Positive(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_durationMinutes_Positive")
	private Integer durationMinutes;

	// solo PHYSICAL
	@PositiveOrZero(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_availableCopies_PositiveOrZero")
	private Integer availableCopies;

	// almeno un autore (V: servizio libri). Il service verifica anche che gli id esistano.
	@NotEmpty(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_authorIds_NotEmpty")
	private Set<Long> authorIds = new HashSet<>();

	// almeno un genere
	@NotEmpty(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_genreIds_NotEmpty")
	private Set<Long> genreIds = new HashSet<>();

	/**
	 * Stessa regola dei CHECK della tabella books: ogni formato ha le sue
	 * colonne obbligatorie e quelle che devono restare vuote.
	 * Cosi' l'errore arriva al client come 400 e non come eccezione del database.
	 */
	//JsonIgnore serve per dire a jackson che isFormatConsistent() non è un attributo della classe da inserire nel JSON
	@JsonIgnore
	//AsserTrue fa partire il metodo isFormatConsistent() per validare i campi in base al formato del libro
	@AssertTrue(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Book_formatColumns_Invalid")
	public boolean isFormatConsistent() {
		// formato mancante: l'errore lo da' gia' @NotNull (Book_format_NotNull).
		// Senza questo controllo lo switch su null lancerebbe NullPointerException
		// e il client riceverebbe 500 invece di 400.
		if (format == null) {
			return true;
		}
		return switch (format) {
			case PHYSICAL -> pageCount != null && availableCopies != null && durationMinutes == null;
			case EBOOK -> pageCount != null && availableCopies == null && durationMinutes == null;
			case AUDIOBOOK -> durationMinutes != null && pageCount == null && availableCopies == null;
			default -> false;
		};
	}
}