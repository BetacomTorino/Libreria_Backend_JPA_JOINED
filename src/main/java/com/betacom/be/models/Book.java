package com.betacom.be.models;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ============================================================
 *  CLASSE TEMPORANEA - DA CANCELLARE
 * ------------------------------------------------------------
 *  Stub minimo creato SOLO per far compilare Review/ReviewMessage
 *  finché il gruppo "books" non consegna la vera entità Book.
 *
 *  NON committare questo file: quando arriva il Book definitivo,
 *  cancella questa classe (il mapping di Review si aggancia da solo).
 * ============================================================
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "books")
public class Book {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
}
