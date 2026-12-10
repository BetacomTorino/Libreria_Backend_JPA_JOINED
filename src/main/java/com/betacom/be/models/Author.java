package com.betacom.be.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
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
@Table(name = "authors", uniqueConstraints = @UniqueConstraint(name = "uk_author_user", columnNames = "user"))
public class Author {
	
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
    		name = "first_name", 
    		length = 100, 
    		nullable = false
    		)
    private String firstName;

    @Column(
    		name = "last_name", 
    		length = 100, 
    		nullable = false
    		)
    private String lastName;

    @Column(
    		name = "biography", 
    		columnDefinition = "TEXT"
    		)
    private String biography;

    @Column(
    		name = "photo_path", 
    		length = 255
    		)
    private String photoPath;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
    		name = "user_id", 
    		referencedColumnName = "id", 
    		unique = true
    		)
    private User user;
}
