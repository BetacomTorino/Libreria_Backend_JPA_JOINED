package com.betacom.be.models;

import java.time.Instant;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/** Messaggio di una conversazione collegata a una recensione (es. risposta del venditore/autore). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
		name = "review_messages",
		indexes = {
				// conversazione in ordine cronologico per recensione
				@Index(name = "idx_review_messages_review_created", columnList = "review_id, created_at"),
				// ricerca dei messaggi per mittente
				@Index(name = "idx_review_messages_sender", columnList = "sender_id")
		}
		)
public class ReviewMessage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// Recensione a cui appartiene il messaggio.
	@ManyToOne(
			fetch = FetchType.LAZY,
			optional = false
			)
	@JoinColumn(
			name = "review_id",
			referencedColumnName = "id",
			nullable = false
			)
	// ON DELETE CASCADE: eliminando la recensione spariscono anche i suoi messaggi
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Review review;

	// Utente che ha scritto il messaggio (può essere l'autore della recensione o un altro utente).
	@ManyToOne(
			fetch = FetchType.LAZY,
			optional = false
			)
	@JoinColumn(
			name = "sender_id",
			referencedColumnName = "id",
			nullable = false
			)
	private User sender;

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
	
	// Valorizzato solo quando il messaggio viene modificato dal suo mittente 
		@Column(
				name = "updated_at"
				)
		private Instant updatedAt;
}
