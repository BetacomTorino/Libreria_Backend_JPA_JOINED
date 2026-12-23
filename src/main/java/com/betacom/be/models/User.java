package com.betacom.be.models;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users", uniqueConstraints = {
		@UniqueConstraint(name = "uk_users_username", columnNames = "username"),
		@UniqueConstraint(name = "uk_users_email", columnNames = "email")
})
public class User {
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
    		name = "username", 
    		length = 50, 
    		nullable = false
    		)
    private String username;

    @Column(
    		name = "email", 
    		length = 255, 
    		nullable = false
    		)
    private String email;

    @Column(
    		name = "password_hash", 
    		length = 100, 
    		nullable = false
    		)
    private String passwordHash;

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
    		name = "phone", 
    		length = 20
    		)
    private String phone;

    @Column(
    		name = "photo_path", 
    		length = 255
    		)
    private String photoPath;

    @Embedded
    private Address address;

    @Enumerated(EnumType.STRING)
    @Column(
    		name = "role", 
    		length = 20, 
    		nullable = false)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(
    		name = "status", 
    		length = 20, 
    		nullable = false)
    private UserStatus status;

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

	 /** Quando l'account e' stato eliminato; null se non lo e' o se e' gia' stato anonimizzato. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    @OneToOne(
    		mappedBy = "user", 
    		fetch = FetchType.LAZY
    		)
    private Author author;

    @OneToMany(
    		mappedBy = "user", 
    		fetch = FetchType.LAZY
    		)
    private List<AuthorRequest> authorRequests = new ArrayList<>();
}
