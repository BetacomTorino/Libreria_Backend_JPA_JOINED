package com.betacom.be.models;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

import com.betacom.be.enums.BooksStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "books", uniqueConstraints = @UniqueConstraint(name = "uk_books_isbn", columnNames = "isbn"))
public class Books {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;
	@Column(
			length = 13,
			nullable = false,
			unique = true
			)
	private String isbn;
	@Column(
			length = 255,
			nullable = false
			)
	private String title;
	@Column(
			nullable = false,
			columnDefinition = "TEXT"
			)
	private String description;
	@Column(
			length = 20,
			nullable = false
			)
	private String format;
	@Column(
			length = 50,
			nullable = false
			)
	private String language;
	@Column(
			length = 150,
			nullable = false
			)
	private String publisher;
	/*
	 * per usare @DateTimeFormat dobbiamo ricevere il dato attraverso @RequestParam
	 * da spostare nel DTO
	 * */
	@DateTimeFormat(
			iso = ISO.DATE,
			fallbackPatterns = {"dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd"}
			)
	@Column(
			name = "publication_date",
			nullable = false
			)
	private LocalDate publicationDate;
	@Column(
			name = "purchase_price",
			nullable = false
			)
	private BigDecimal purchasePrice;
	
	@Column(
			name = "rental_price",
			nullable = false
			)
	private BigDecimal rentalPrice;
	@Column(
			name = "cover_path",
			length = 255,
			nullable = true
			)
	private String coverPath;
	@Enumerated(EnumType.STRING)
	@Column(
			length = 20,
			nullable = false
			)
	private BooksStatus status;
	@Column(
			name = "rejection_reason",
			nullable = true,
			columnDefinition = "TEXT"
			)
	private String rejectionReason;
	@Column(
			name = "created_at",
			nullable = false
			)
	private Instant createdAt;
	@ManyToOne(
			fetch = FetchType.LAZY,
			optional = false
			)
	@JoinColumn(
			name = "category_id",
			referencedColumnName = "id",
			nullable = false
			)
	private Category category;
	@Column(
			name = "page_count",
			nullable = true
			)
	private Integer pageCount;
	@Column(
			name = "duration_minutes",
			nullable = true
			)
	private Integer durationMinutes;
	@Column(
			name = "available_copies",
			nullable = true
			)
	private Integer availableCopies;
	@Column(
			name = "file_path",
			length = 255,
			nullable = true
			)
	private String filePath;
}
