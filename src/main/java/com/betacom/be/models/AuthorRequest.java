package com.betacom.be.models;

import java.time.Instant;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import com.betacom.be.enums.RequestStatus;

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

@Getter
@Setter
@ToString
@NoArgsConstructor
@Entity
@Table(
		name = "author_requests",
		indexes = {
				@Index(name = "idx_author_requests_user_id", columnList = "user_id"),
				@Index(name = "idx_author_requests_claimed_author_id", columnList = "claimed_author_id")
		},
		check = @CheckConstraint(
				name = "chk_author_requests_rejection_reason",
				constraint = "(status = 'REJECTED') = (rejection_reason IS NOT NULL)"
				)
		)
public class AuthorRequest {
	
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
    @ToString.Exclude
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
    		name = "claimed_author_id", 
    		referencedColumnName = "id"
    		)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    @ToString.Exclude
    private Author claimedAuthor;

    @Column(
    		name = "biography", 
    		columnDefinition = "TEXT", 
    		nullable = false
    		)
    private String biography;

    @Enumerated(EnumType.STRING)
    @Column(
    		name = "status", 
    		length = 20, 
    		nullable = false
    		)
    private RequestStatus status;

    @Column(
    		name = "rejection_reason", 
    		columnDefinition = "TEXT"
    		)
    private String rejectionReason;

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

    @Column(name = "decided_at")
    private Instant decidedAt;
}
