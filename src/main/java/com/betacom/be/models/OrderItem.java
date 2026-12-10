package com.betacom.be.models;

import java.awt.print.Book;
import java.math.BigDecimal;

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
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Riga di un ordine: un libro acquistato o noleggiato.
 * unit_price e' il prezzo al momento dell'ordine (non cambia se cambia il prezzo del libro).
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@Entity
@Table(
		name = "order_items",
		indexes = {
				@Index(name = "idx_order_items_order_id", columnList = "order_id"),
				@Index(name = "idx_order_items_book_id", columnList = "book_id")
		},
		check = {
				@CheckConstraint(
						name = "chk_order_items_quantity",
						constraint = "quantity > 0 AND (type <> 'RENTAL' OR quantity = 1)"
						),
				@CheckConstraint(
						name = "chk_order_items_unit_price",
						constraint = "unit_price >= 0"
						)
		}
		)
public class OrderItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ToString.Exclude
	@ManyToOne(
			fetch = FetchType.LAZY,
			optional = false
			)
	@JoinColumn(
			name = "order_id",
			referencedColumnName = "id",
			nullable = false
			)
	private Order order;

	@ToString.Exclude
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

	@Column(
			name = "unit_price",
			precision = 10,
			scale = 2,
			nullable = false
			)
	private BigDecimal unitPrice;
}