package com.betacom.be.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.enums.ItemType;
import com.betacom.be.models.CartItem;

public interface ICartItemRepository extends JpaRepository<CartItem, Long> {

	/** Righe del carrello dell'utente, dalla piu' vecchia. Il libro viene caricato nella stessa query. */
	@EntityGraph(attributePaths = "book")
	List<CartItem> findByUserIdOrderByCreatedAtAsc(Long userId);

	/** Esiste gia' una riga con lo stesso libro e tipo? Se si', si aumenta la quantita'. */
	Optional<CartItem> findByUserIdAndBookIdAndType(Long userId, Long bookId, ItemType type);

	/** Riga del carrello solo se appartiene all'utente: modifica quantita' e rimozione. */
	Optional<CartItem> findByIdAndUserId(Long id, Long userId);

	/** Il rinnovo di questo noleggio e' gia' nel carrello? */
	boolean existsByRenewalOfRentalId(Long rentalId);

	/** Svuota il carrello dell'utente. */
	void deleteByUserId(Long userId);
}