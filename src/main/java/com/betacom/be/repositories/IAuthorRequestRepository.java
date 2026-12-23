package com.betacom.be.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.enums.RequestStatus;
import com.betacom.be.models.AuthorRequest;

public interface IAuthorRequestRepository extends JpaRepository<AuthorRequest, Long> {

	/** Le richieste di un utente, dalla piu' recente ("le mie richieste"). */
	@EntityGraph(attributePaths = {"user", "claimedAuthor"})
	List<AuthorRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

	/** Admin: richieste in un certo stato (es. PENDING = da valutare), dalla piu' vecchia. */
	@EntityGraph(attributePaths = {"user", "claimedAuthor"})
	List<AuthorRequest> findByStatusOrderByCreatedAtAsc(RequestStatus status);

	/** Admin: tutte le richieste, dalla piu' recente. */
	@EntityGraph(attributePaths = {"user", "claimedAuthor"})
	List<AuthorRequest> findAllByOrderByCreatedAtDesc();

	/** Una richiesta solo se appartiene all'utente (modifica/ritiro della propria richiesta). */
	@EntityGraph(attributePaths = {"user", "claimedAuthor"})
	Optional<AuthorRequest> findByIdAndUserId(Long id, Long userId);

	/**
	 * Una sola richiesta PENDING per utente (schema logico §5.4).
	 * Senza Flyway l'indice unico parziale non c'e': il controllo si fa nel service con questo metodo.
	 */
	boolean existsByUserIdAndStatus(Long userId, RequestStatus status);

	/** true se la scheda autore e' gia' rivendicata da una richiesta in quello stato (es. PENDING). */
	boolean existsByClaimedAuthorIdAndStatus(Long authorId, RequestStatus status);

	/** Numero di richieste in un certo stato (statistiche). */
	long countByStatus(RequestStatus status);

	/** Elimina tutte le richieste di un utente (anonimizzazione dell'account). */
	void deleteByUserId(Long userId);
}