package com.betacom.be.services.implementations;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.AuthorRequestDecisionReq;
import com.betacom.be.DTO.input.AuthorRequestReq;
import com.betacom.be.DTO.output.AuthorRequestDTO;
import com.betacom.be.enums.RequestStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.AuthorRequestMap;
import com.betacom.be.models.Author;
import com.betacom.be.models.AuthorRequest;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IAuthorRequestRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IAuthorRequestServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class AuthorRequestImpl implements IAuthorRequestServices {

	private final IAuthorRequestRepository requestRepository;
	private final IAuthorRepository authorRepository;
	private final IUserRepository userRepository;

	/* ===================== UTENTE ===================== */

	@Override
	@Transactional
	public AuthorRequestDTO create(Long userId, AuthorRequestReq req) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> LibreriaException.notFound("user_not_found"));

		// una sola richiesta PENDING per utente (§5.4)
		if (requestRepository.existsByUserIdAndStatus(userId, RequestStatus.PENDING))
			throw LibreriaException.conflict("authorrequest_pending_exists");

		AuthorRequest r = new AuthorRequest();
		r.setUser(user);
		r.setClaimedAuthor(resolveClaimedAuthor(req.getClaimedAuthorId()));
		r.setBiography(req.getBiography().trim());
		r.setStatus(RequestStatus.PENDING);
		r.setCreatedAt(Instant.now());

		requestRepository.save(r);
		log.debug("creata richiesta autore {} per utente {}", r.getId(), userId);
		return AuthorRequestMap.buildAuthorRequestDTO(r);
	}

	@Override
	@Transactional(readOnly = true)
	public List<AuthorRequestDTO> listMine(Long userId) {
		return AuthorRequestMap.buildAuthorRequestDTOList(
				requestRepository.findByUserIdOrderByCreatedAtDesc(userId));
	}

	@Override
	@Transactional
	public AuthorRequestDTO updateMine(Long userId, AuthorRequestReq req) {
		AuthorRequest r = requestRepository.findByIdAndUserId(req.getId(), userId)
				.orElseThrow(() -> LibreriaException.notFound("authorrequest_not_found"));
		requirePending(r);

		r.setBiography(req.getBiography().trim());
		r.setClaimedAuthor(resolveClaimedAuthor(req.getClaimedAuthorId()));
		log.debug("modificata richiesta autore {}", r.getId());
		return AuthorRequestMap.buildAuthorRequestDTO(r);
	}

	@Override
	@Transactional
	public void withdrawMine(Long userId, Long id) {
		AuthorRequest r = requestRepository.findByIdAndUserId(id, userId)
				.orElseThrow(() -> LibreriaException.notFound("authorrequest_not_found"));
		requirePending(r);

		requestRepository.delete(r);
		log.debug("ritirata richiesta autore {}", id);
	}

	/* ===================== ADMIN ===================== */

	@Override
	@Transactional(readOnly = true)
	public List<AuthorRequestDTO> listForAdmin(RequestStatus status) {
		List<AuthorRequest> requests = (status == null)
				? requestRepository.findAllByOrderByCreatedAtDesc()
				: requestRepository.findByStatusOrderByCreatedAtAsc(status);
		return AuthorRequestMap.buildAuthorRequestDTOList(requests);
	}

	@Override
	@Transactional(readOnly = true)
	public AuthorRequestDTO getForAdmin(Long id) {
		return AuthorRequestMap.buildAuthorRequestDTO(findRequest(id));
	}

	@Override
	@Transactional
	public AuthorRequestDTO decide(Long id, AuthorRequestDecisionReq req) {
		AuthorRequest r = findRequest(id);
		requirePending(r);

		r.setDecidedAt(Instant.now());

		if (req.getStatus() == RequestStatus.REJECTED) {
			r.setStatus(RequestStatus.REJECTED);
			r.setRejectionReason(req.getRejectionReason().trim());
			log.debug("richiesta autore {} RIFIUTATA", id);
			return AuthorRequestMap.buildAuthorRequestDTO(r);
		}

		// APPROVED: collega/crea la scheda autore e promuove l'utente
		r.setStatus(RequestStatus.APPROVED);
		r.setRejectionReason(null);

		User user = r.getUser();
		Author author = r.getClaimedAuthor();
		if (author != null) {
			// scheda esistente rivendicata: non deve essere già di un altro account
			if (author.getUser() != null && !author.getUser().getId().equals(user.getId()))
				throw LibreriaException.conflict("author_already_linked");
			author.setUser(user);
		} else {
			// nessuna scheda indicata: ne creo una nuova dai dati dell'utente
			author = new Author();
			author.setFirstName(user.getFirstName());
			author.setLastName(user.getLastName());
			author.setBiography(r.getBiography());
			author.setUser(user);
			authorRepository.save(author);
		}

		user.setRole(UserRole.AUTHOR);
		log.debug("richiesta autore {} APPROVATA: utente {} -> AUTHOR, scheda {}", id, user.getId(), author.getId());
		return AuthorRequestMap.buildAuthorRequestDTO(r);
	}

	/* ===================== SUPPORTO ===================== */

	private AuthorRequest findRequest(Long id) {
		return requestRepository.findById(id)
				.orElseThrow(() -> LibreriaException.notFound("authorrequest_not_found"));
	}

	private void requirePending(AuthorRequest r) {
		if (r.getStatus() != RequestStatus.PENDING)
			throw LibreriaException.conflict("authorrequest_not_pending");
	}

	/** Risolve la scheda autore rivendicata (se indicata) e verifica che non sia già
	 *  oggetto di un'altra richiesta PENDING. */
	private Author resolveClaimedAuthor(Long claimedAuthorId) {
		if (claimedAuthorId == null)
			return null;
		Author author = authorRepository.findById(claimedAuthorId)
				.orElseThrow(() -> LibreriaException.notFound("author_not_found"));
		if (requestRepository.existsByClaimedAuthorIdAndStatus(claimedAuthorId, RequestStatus.PENDING))
			throw LibreriaException.conflict("authorrequest_author_claimed");
		return author;
	}
}
