package com.betacom.be.models;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "books", uniqueConstraints = @UniqueConstraint(name = "uk_book_isbn", columnNames = "isbn"))
public class Book {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(
			length = 13,
			nullable = false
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
	@Enumerated(EnumType.STRING)
	@Column(
			length = 20,
			nullable = false
			)
	private BookFormat format;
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
			precision = 10, 
			scale = 2,
			nullable = false
			)
	private BigDecimal purchasePrice;
	
	@Column(
			name = "rental_price",
			precision = 10, 
			scale = 2,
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
	/*
	 * non uso @CreationTimestamp per avere le registrazioni 
	 * effettuate in blocco con lo stesso orario
	 * */
	@Column(
			name = "created_at",
			nullable = false,
			updatable = false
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
			nullable = true,
			check = @CheckConstraint(name = "ck_books_available_copies", constraint = "available_copies >= 0")
			)
	private Integer availableCopies;
	@Column(
			name = "file_path",
			length = 255,
			nullable = true
			)
	private String filePath;
	
	/*
	 * uso dei set al posto delle liste per evitare duplicati
	 * */
	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
	    name = "book_authors",
	    joinColumns = @JoinColumn(name = "book_id"),
	    inverseJoinColumns = @JoinColumn(name = "author_id")
	)
	private Set<Author> authors = new HashSet<>();
	
	/*
	 * uso dei set al posto delle liste per evitare duplicati
	 * */
	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
	    name = "book_genres",
	    joinColumns = @JoinColumn(name = "book_id"),
	    inverseJoinColumns = @JoinColumn(name = "genre_id")
	)
	
	private Set<Genre> genres = new HashSet<>();
}
