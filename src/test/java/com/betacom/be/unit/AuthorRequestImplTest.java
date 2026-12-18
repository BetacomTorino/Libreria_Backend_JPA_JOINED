package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.betacom.be.DTO.input.AuthorRequestDecisionReq;
import com.betacom.be.DTO.input.AuthorRequestReq;
import com.betacom.be.DTO.output.AuthorRequestDTO;
import com.betacom.be.enums.RequestStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Author;
import com.betacom.be.models.AuthorRequest;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IAuthorRequestRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.implementations.AuthorRequestImpl;

/** Unit test di AuthorRequestImpl (Mockito, nessun contesto Spring). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthorRequestImplTest {

	@Mock private IAuthorRequestRepository requestRepository;
	@Mock private IAuthorRepository authorRepository;
	@Mock private IUserRepository userRepository;
	@InjectMocks private AuthorRequestImpl impl;

	private User user(long id) {
		User u = new User();
		u.setId(id);
		u.setUsername("user" + id);
		u.setFirstName("Nome" + id);
		u.setLastName("Cognome" + id);
		u.setRole(UserRole.USER);
		return u;
	}

	private Author author(long id, User linked) {
		Author a = new Author();
		a.setId(id);
		a.setFirstName("A");
		a.setLastName("B");
		a.setUser(linked);
		return a;
	}

	private AuthorRequest request(long id, User u, RequestStatus st, Author claimed) {
		AuthorRequest r = new AuthorRequest();
		r.setId(id);
		r.setUser(u);
		r.setStatus(st);
		r.setClaimedAuthor(claimed);
		r.setBiography("bio");
		r.setCreatedAt(Instant.now());
		return r;
	}

	private AuthorRequestReq req(Long id, String bio, Long claimedAuthorId) {
		AuthorRequestReq r = new AuthorRequestReq();
		r.setId(id);
		r.setBiography(bio);
		r.setClaimedAuthorId(claimedAuthorId);
		return r;
	}

	private AuthorRequestDecisionReq decision(RequestStatus st, String reason) {
		AuthorRequestDecisionReq d = new AuthorRequestDecisionReq();
		d.setStatus(st);
		d.setRejectionReason(reason);
		return d;
	}

	/* ---------- create ---------- */

	@Test
	void create_userNotFound_404() {
		when(userRepository.findById(1L)).thenReturn(Optional.empty());
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(1L, req(null, "bio", null)));
		assertEquals("user_not_found", ex.getCode());
	}

	@Test
	void create_pendingExists_conflict() {
		when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L)));
		when(requestRepository.existsByUserIdAndStatus(1L, RequestStatus.PENDING)).thenReturn(true);
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(1L, req(null, "bio", null)));
		assertEquals("authorrequest_pending_exists", ex.getCode());
	}

	@Test
	void create_success_noClaimedAuthor() {
		when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L)));
		when(requestRepository.existsByUserIdAndStatus(1L, RequestStatus.PENDING)).thenReturn(false);
		AuthorRequestDTO dto = impl.create(1L, req(null, "  la mia bio  ", null));
		assertEquals(RequestStatus.PENDING, dto.getStatus());
		assertEquals("la mia bio", dto.getBiography());
		verify(requestRepository).save(any(AuthorRequest.class));
	}

	@Test
	void create_claimedAuthorNotFound_404() {
		when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L)));
		when(requestRepository.existsByUserIdAndStatus(1L, RequestStatus.PENDING)).thenReturn(false);
		when(authorRepository.findById(5L)).thenReturn(Optional.empty());
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(1L, req(null, "bio", 5L)));
		assertEquals("author_not_found", ex.getCode());
	}

	@Test
	void create_claimedAuthorAlreadyClaimed_conflict() {
		when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L)));
		when(requestRepository.existsByUserIdAndStatus(1L, RequestStatus.PENDING)).thenReturn(false);
		when(authorRepository.findById(5L)).thenReturn(Optional.of(author(5L, null)));
		when(requestRepository.existsByClaimedAuthorIdAndStatus(5L, RequestStatus.PENDING)).thenReturn(true);
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.create(1L, req(null, "bio", 5L)));
		assertEquals("authorrequest_author_claimed", ex.getCode());
	}

	/* ---------- updateMine / withdrawMine ---------- */

	@Test
	void updateMine_notFound_404() {
		when(requestRepository.findByIdAndUserId(3L, 1L)).thenReturn(Optional.empty());
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.updateMine(1L, req(3L, "bio", null)));
		assertEquals("authorrequest_not_found", ex.getCode());
	}

	@Test
	void updateMine_notPending_conflict() {
		when(requestRepository.findByIdAndUserId(3L, 1L))
				.thenReturn(Optional.of(request(3L, user(1L), RequestStatus.APPROVED, null)));
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.updateMine(1L, req(3L, "bio", null)));
		assertEquals("authorrequest_not_pending", ex.getCode());
	}

	@Test
	void updateMine_success_changesBiography() {
		when(requestRepository.findByIdAndUserId(3L, 1L))
				.thenReturn(Optional.of(request(3L, user(1L), RequestStatus.PENDING, null)));
		AuthorRequestDTO dto = impl.updateMine(1L, req(3L, " nuova bio ", null));
		assertEquals("nuova bio", dto.getBiography());
	}

	@Test
	void withdrawMine_success_deletes() {
		AuthorRequest r = request(3L, user(1L), RequestStatus.PENDING, null);
		when(requestRepository.findByIdAndUserId(3L, 1L)).thenReturn(Optional.of(r));
		impl.withdrawMine(1L, 3L);
		verify(requestRepository).delete(r);
	}

	/* ---------- admin: list / get ---------- */

	@Test
	void listForAdmin_nullStatus_usesFindAll() {
		when(requestRepository.findAllByOrderByCreatedAtDesc())
				.thenReturn(List.of(request(1L, user(1L), RequestStatus.PENDING, null)));
		assertEquals(1, impl.listForAdmin(null).size());
	}

	@Test
	void listForAdmin_withStatus_usesFindByStatus() {
		when(requestRepository.findByStatusOrderByCreatedAtAsc(RequestStatus.PENDING))
				.thenReturn(List.of(request(1L, user(1L), RequestStatus.PENDING, null),
						request(2L, user(2L), RequestStatus.PENDING, null)));
		assertEquals(2, impl.listForAdmin(RequestStatus.PENDING).size());
	}

	@Test
	void getForAdmin_notFound_404() {
		when(requestRepository.findById(9L)).thenReturn(Optional.empty());
		assertThrows(LibreriaException.class, () -> impl.getForAdmin(9L));
	}

	/* ---------- admin: decide ---------- */

	@Test
	void decide_notPending_conflict() {
		when(requestRepository.findById(3L))
				.thenReturn(Optional.of(request(3L, user(1L), RequestStatus.APPROVED, null)));
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.decide(3L, decision(RequestStatus.APPROVED, null)));
		assertEquals("authorrequest_not_pending", ex.getCode());
	}

	@Test
	void decide_reject_setsReason() {
		when(requestRepository.findById(3L))
				.thenReturn(Optional.of(request(3L, user(1L), RequestStatus.PENDING, null)));
		AuthorRequestDTO dto = impl.decide(3L, decision(RequestStatus.REJECTED, "  non idoneo  "));
		assertEquals(RequestStatus.REJECTED, dto.getStatus());
		assertEquals("non idoneo", dto.getRejectionReason());
	}

	@Test
	void decide_approve_claimedByAnotherAccount_conflict() {
		User owner = user(1L);
		User other = user(2L);
		Author claimed = author(5L, other); // gia' collegata a un altro account
		when(requestRepository.findById(3L))
				.thenReturn(Optional.of(request(3L, owner, RequestStatus.PENDING, claimed)));
		LibreriaException ex = assertThrows(LibreriaException.class,
				() -> impl.decide(3L, decision(RequestStatus.APPROVED, null)));
		assertEquals("author_already_linked", ex.getCode());
	}

	@Test
	void decide_approve_withClaimedAuthor_linksAndPromotes() {
		User owner = user(1L);
		Author claimed = author(5L, null);
		when(requestRepository.findById(3L))
				.thenReturn(Optional.of(request(3L, owner, RequestStatus.PENDING, claimed)));
		AuthorRequestDTO dto = impl.decide(3L, decision(RequestStatus.APPROVED, null));
		assertEquals(RequestStatus.APPROVED, dto.getStatus());
		assertEquals(owner, claimed.getUser());          // scheda collegata all'utente
		assertEquals(UserRole.AUTHOR, owner.getRole());   // utente promosso
	}

	@Test
	void decide_approve_withoutClaimedAuthor_createsAuthorAndPromotes() {
		User owner = user(1L);
		when(requestRepository.findById(3L))
				.thenReturn(Optional.of(request(3L, owner, RequestStatus.PENDING, null)));
		AuthorRequestDTO dto = impl.decide(3L, decision(RequestStatus.APPROVED, null));
		assertEquals(RequestStatus.APPROVED, dto.getStatus());
		assertEquals(UserRole.AUTHOR, owner.getRole());
		verify(authorRepository).save(any(Author.class)); // nuova scheda creata
	}
}
