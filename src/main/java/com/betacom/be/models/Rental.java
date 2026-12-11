package com.betacom.be.models;

import java.math.BigDecimal;
import java.time.Instant;

import com.betacom.be.enums.RentalStatus;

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
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@Entity
@Table(
		name = "rentals",
				uniqueConstraints = {
						// un noleggio nasce da una sola riga d'ordine
						@UniqueConstraint(name = "uk_rentals_order_item", columnNames = "order_item_id"),
						// un noleggio si rinnova al massimo una volta
						@UniqueConstraint(name = "uk_rentals_previous_rental", columnNames = "previous_rental_id")
				},
		indexes = {
				@Index(name = "idx_rentals_book_id", columnList = "book_id"),
				@Index(name = "idx_rentals_status_due_at", columnList = "status, due_at")
		},
		check = {
				@CheckConstraint(
						name = "chk_rentals_due_after_start",
						constraint = "due_at >= start_at"
						),
				@CheckConstraint(
						name = "chk_rentals_penalty_amount",
						constraint = "penalty_amount >= 0"
						)
		}
)
public class Rental {

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

	// Generazione: ogni noleggio nasce da una e una sola riga d'ordine
    @OneToOne(
    		fetch = FetchType.LAZY,
    		optional = false
    		)
    @JoinColumn(
    		name = "order_item_id",
    		referencedColumnName = "id",
    		nullable = false
    		)
    @ToString.Exclude
    private OrderItem orderItem;

    @ManyToOne(
    		fetch = FetchType.LAZY,
    		optional = false
    		)
    @JoinColumn(
    		name = "user_id",
    		referencedColumnName = "id",
    		nullable = false
    		)
    @ToString.Exclude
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
    @ToString.Exclude
    private Book book;

    // Rinnovo: il noleggio che questo rinnova (autoriferimento, al massimo un rinnovo per noleggio)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
    		name = "previous_rental_id",
    		referencedColumnName = "id"
    		)
    @ToString.Exclude
    private Rental previousRental;

    @Enumerated(EnumType.STRING)
    @Column(
    		name = "status",
    		length = 20,
    		nullable = false
    		)
    private RentalStatus status;

    @Column(name = "picked_up_at")
    private Instant pickedUpAt;

    @Column(name = "start_at")
    private Instant startAt;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(name = "returned_at")
    private Instant returnedAt;

    // Solo l'importo finale, calcolato alla restituzione con il parametro in vigore
    @Column(
    		name = "penalty_amount",
    		precision = 10,
    		scale = 2
    		)
    private BigDecimal penaltyAmount;

    @Column(name = "penalty_paid_at")
    private Instant penaltyPaidAt;
}