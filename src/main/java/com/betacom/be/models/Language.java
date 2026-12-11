package com.betacom.be.models;

import java.util.List;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
		name = "languages", 
		uniqueConstraints = @UniqueConstraint(name = "uk_languages_lang", columnNames = "lang"),
		check = @CheckConstraint(name = "chk_languages_lang_column", constraint = "lang IS NOT NULL AND lang ~ '^[A-Za-zÀ-ÿ]+( [A-Za-zÀ-ÿ]+)*$'")
		)
public class Language {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@Column(
			name = "lang",
			length = 20,
			nullable = false
			)
	private String lang;
	
	@OneToMany(mappedBy = "language")
    private List<Book> books;
}
