package com.betacom.be.models;

import java.time.Instant;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import com.betacom.be.enums.ItemType;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Riga del carrello: un libro da acquistare o noleggiare.
 * Il carrello non e' storico: le righe spariscono con l'utente, il libro o il noleggio rinnovato.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
		name = "cart_items",
		uniqueConstraints = {
				// una sola riga per libro e tipo: si aumenta la quantita'
				@UniqueConstraint(
						name = "uk_cart_items_user_book_type",
						columnNames = { "user_id", "book_id", "type" }
						),
				// un noleggio si rinnova al massimo una volta
				@UniqueConstraint(
						name = "uk_cart_items_renewal_of_rental",
						columnNames = "renewal_of_rental_id"
						)
		},
		indexes = @Index(name = "idx_cart_items_book_id", columnList = "book_id"),
		check = {
				@CheckConstraint(
						name = "chk_cart_items_quantity",
						constraint = "quantity > 0 AND (type <> 'RENTAL' OR quantity = 1)"
						),
				@CheckConstraint(
						name = "chk_cart_items_renewal_type",
						constraint = "renewal_of_rental_id IS NULL OR type = 'RENTAL'"
						)
		}
		)
public class CartItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(
			fetch = FetchType.LAZY,
			optional = false
			)
	@JoinColumn(
			name = "user_id",
			referencedColumnName = "id",
			nullable = false
			)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private User user;

	@ManyToOne(
			fetch = FetchType.LAZY,
			optional = false
			)
	@JoinColumn(
			name = "book_id",
			referencedColumnName = "id",
			nullable = false
			)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Book book;

	@Enumerated(EnumType.STRING)
	@Column(
			name = "type",
			length = 20,
			nullable = false
			)
	private ItemType type;

	@Column(
			name = "quantity",
			nullable = false
			)
	private Integer quantity;

	/*
	 * @CreationTimestamp non lo metto perché durante la registrazione di più cose contemporaneamente
	 * si creano date leggermente diverse per orario
	 */
	@Column(
			name = "created_at",
			nullable = false,
			updatable = false
			)
	private Instant createdAt;

	// null = noleggio nuovo; valorizzato = rinnovo di quel noleggio
	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(
			name = "renewal_of_rental_id",
			referencedColumnName = "id"
			)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Rental renewalOfRental;
}