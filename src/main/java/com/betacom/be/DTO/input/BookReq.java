package com.betacom.be.DTO.input;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

import com.betacom.be.models.Author;
import com.betacom.be.models.Category;
import com.betacom.be.models.Genre;

public class BookReq {
	private Long id;
	private String isbn;
	private String title;
	private String description;
	private String language;
	private String publisher;
	@DateTimeFormat(
			iso = ISO.DATE,
			fallbackPatterns = {"dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd"}
			)
	private BigDecimal purchasePrice;
	private BigDecimal rentalPrice;
	private String coverPath;
	private String rejectionReason;
	private Instant createdAt;
	private Category category;
	private Integer pageCount;
	private Integer durationMinutes;
	private Integer availableCopies;
	private String filePath;
	private Set<Author> authors = new HashSet<>();
	private Set<Genre> genres = new HashSet<>();
}
