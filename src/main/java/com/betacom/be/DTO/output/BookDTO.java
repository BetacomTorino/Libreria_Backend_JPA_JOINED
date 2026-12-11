package com.betacom.be.DTO.output;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Libro come lo vede il client. Non contiene entity (niente lazy proxy e
 * niente dati dell'account autore) ne' il percorso del file a pagamento:
 * ebook e audiolibri si scaricano solo da un endpoint che controlla l'acquisto
 * o il noleggio, qui c'e' solo il flag hasFile.
 * I campi null (es. durationMinutes per un libro fisico) non vengono inviati.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BookDTO {
	private Long id;
	private String isbn;
	private String title;
	private String description;
	private BookFormat format;
	private BooksStatus status;
	private LanguageDTO language;
	private String publisher;
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private LocalDate publicationDate;
	private BigDecimal purchasePrice;
	private BigDecimal rentalPrice;
	private String coverPath;
	// valorizzato solo per l'autore del libro e per l'admin (vedi BookMap)
	private String rejectionReason;
	private Instant createdAt;
	private CategoryDTO category;
	private Integer pageCount;
	private Integer durationMinutes;
	private Integer availableCopies;

	// derivati
	/** PHYSICAL: copie > 0; ebook e audiolibro: sempre true. */
	private Boolean available;
	/** true se il file di ebook/audiolibro e' stato caricato. */
	private Boolean hasFile;
	/** Calcolati dal service con una query sulle recensioni (non salvati). */
	private Double averageRating;
	private Long reviewCount;
	
	//Builder.Default serve per il mapper per non avere errori nella creazione del DTO
	@Builder.Default
	private List<AuthorDTO> authors = new ArrayList<>();
	//Builder.Default serve per il mapper per non avere errori nella creazione del DTO
	@Builder.Default
	private List<GenreDTO> genres = new ArrayList<>();
}
