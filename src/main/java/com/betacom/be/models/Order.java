package com.betacom.be.models;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.betacom.be.enums.DeliveryMethod;
import com.betacom.be.enums.OrderStatus;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Ordine effettuato da un utente al checkout.
 * total_amount e' "congelato" al pagamento (ridondanza voluta, schema logico §1.1).
 * L'indirizzo di spedizione e' una copia di quello dell'utente, con prefisso shipping_ (§1.3).
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@Entity
@Table(
		name = "orders",
		indexes = {
				@Index(name = "idx_orders_user_id", columnList = "user_id"),
				@Index(name = "idx_orders_status", columnList = "status")
		},
		check = {
				@CheckConstraint(
						name = "chk_orders_total_amount",
						constraint = "total_amount >= 0"
						),
				@CheckConstraint(
						name = "chk_orders_card_last4",
						constraint = "card_last4 ~ '^[0-9]{4}$'"
						),
				@CheckConstraint(
						name = "chk_orders_shipping_address",
						constraint = "COALESCE(delivery_method = 'SHIPPING', false) = ("
								+ "shipping_street IS NOT NULL AND shipping_city IS NOT NULL "
								+ "AND shipping_zip_code IS NOT NULL AND shipping_province IS NOT NULL)"
						)
		}
		)
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ToString.Exclude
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

	@Column(
			name = "total_amount",
			precision = 10,
			scale = 2,
			nullable = false
			)
	private BigDecimal totalAmount;

	@Column(
			name = "card_last4",
			columnDefinition = "CHAR(4)",
			length = 4,
			nullable = false
			)
	private String cardLast4;

	/** Presente solo se l'ordine contiene acquisti fisici (V9, controllato nel checkout). */
	@Enumerated(EnumType.STRING)
	@Column(
			name = "delivery_method",
			length = 20
			)
	private DeliveryMethod deliveryMethod;

	@Embedded
	@AttributeOverrides({
		@AttributeOverride(name = "street",   column = @Column(name = "shipping_street",   length = 255)),
		@AttributeOverride(name = "city",     column = @Column(name = "shipping_city",     length = 100)),
		@AttributeOverride(name = "zipCode",  column = @Column(name = "shipping_zip_code", length = 5)),
		@AttributeOverride(name = "province", column = @Column(name = "shipping_province", columnDefinition = "CHAR(2)", length = 2))
	})
	private Address shippingAddress;

	@Enumerated(EnumType.STRING)
	@Column(
			name = "status",
			length = 20,
			nullable = false
			)
	private OrderStatus status;

	@Column(name = "shipped_at")
	private Instant shippedAt;

	@Column(name = "delivered_at")
	private Instant deliveredAt;

	@Column(name = "picked_up_at")
	private Instant pickedUpAt;

	/** Almeno una riga: il vincolo si controlla nel checkout. */
	@ToString.Exclude
	@OneToMany(
			mappedBy = "order",
			fetch = FetchType.LAZY,
			cascade = CascadeType.ALL
			)
	private List<OrderItem> items = new ArrayList<>();

	/** Aggiunge una riga tenendo allineati entrambi i lati della relazione. */
	public void addItem(OrderItem item) {
		items.add(item);
		item.setOrder(this);
	}
}