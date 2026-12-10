package com.betacom.be.models;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;

/** Recensione lasciata da un utente su un libro. */
@Slf4j 
@Getter 
@Setter 
@NoArgsConstructor
@Entity
@Table(
		name = "reviews",
		// una sola recensione per utente per libro
		uniqueConstraints = @UniqueConstraint(
				name = "uk_reviews_user_book",
				columnNames = { "user_id", "book_id" }
				),
		// indice per caricare le recensioni nel dettaglio libro
		indexes = @Index(
				name = "idx_reviews_book_id",
				columnList = "book_id"
				),
				check = @CheckConstraint(
						name = "chk_reviews_rating",
						constraint = "rating BETWEEN 1 AND 5"
						)
		)
public class Review {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// Autore della recensione. Un utente può scrivere molte recensioni.
	@ManyToOne(
			fetch = FetchType.LAZY,
			optional = false
			)
	@JoinColumn(
			name = "user_id",
			referencedColumnName = "id",
			nullable = false
			)
	private User user;

	// Libro recensito. Un libro può avere molte recensioni.
	@ManyToOne(
			fetch = FetchType.LAZY,
			optional = false
			)
	@JoinColumn(
			name = "book_id",
			referencedColumnName = "id",
			nullable = false
			)
	private Book book;

	// Voto numerico tra 1 e 5: il range è garantito da un CHECK a livello di DB.
	// La stessa validazione va comunque ripetuta nel DTO/service (@Min(1)/@Max(5)).
	@Column(
			name = "rating",
			nullable = false
			)
	private Short rating;

	@Column(
			name = "text",
			columnDefinition = "TEXT",
			nullable = false
			)
	private String text;

	/*
	 * @CreationTimestamp non lo metto perché durante la creazione di più cose
	 * contemporaneamente si creano date leggermente diverse per orario
	 */
	@Column(
			name = "created_at",
			nullable = false,
			updatable = false
			)
	private Instant createdAt;

	// Valorizzato solo quando la recensione viene modificata.
	@Column(
			name = "updated_at"
			)
	private Instant updatedAt;

	// Lato inverso della conversazione collegata alla recensione.
	// cascade + orphanRemoval: cancellando la recensione via JPA spariscono i suoi messaggi
	// (a livello di DB il taglio è garantito dal ON DELETE CASCADE in ReviewMessage).
	@OneToMany(
			mappedBy = "review",
			fetch = FetchType.LAZY,
			cascade = CascadeType.ALL,
			orphanRemoval = true
			)
	@ToString.Exclude
	private List<ReviewMessage> messages = new ArrayList<>();
}
