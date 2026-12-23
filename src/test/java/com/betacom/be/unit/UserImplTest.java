package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.test.util.ReflectionTestUtils;
import com.betacom.be.repositories.IAuthorRequestRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.betacom.be.DTO.input.UserPasswordReq;
import com.betacom.be.DTO.input.UserProfileReq;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.User;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.implementations.UserImpl;

/** Unit test di UserImpl (profilo, password, disattivazione, gestione admin). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserImplTest {

	@Mock private IUserRepository userRepo;
	@Mock private ICartItemRepository cartRepo;
	@Mock private PasswordEncoder passwordEncoder;
	@Mock private IAuthorRequestRepository requestRepo;
	@InjectMocks private UserImpl impl;

	@BeforeEach
	void cfg() {
		when(userRepo.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
	}

	private User user(long id, UserStatus status) {
		User u = new User();
		u.setId(id);
		u.setUsername("u" + id);
		u.setEmail("e" + id + "@x.com");
		u.setFirstName("Nome");
		u.setLastName("Cognome");
		u.setRole(UserRole.USER);
		u.setStatus(status);
		u.setPasswordHash("HASH");
		return u;
	}

	private UserProfileReq profile() {
		return new UserProfileReq();
	}

	private LibreriaException expect(org.junit.jupiter.api.function.Executable e) {
		return assertThrows(LibreriaException.class, e);
	}

	/* ---------- getProfile ---------- */

	@Test
	void getProfile_notFound_404() {
		when(userRepo.findById(1L)).thenReturn(Optional.empty());
		assertEquals("user_not_found", expect(() -> impl.getProfile(1L)).getCode());
	}

	/* ---------- updateProfile ---------- */

	@Test
	void updateProfile_notActive_forbidden() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.DISABLED)));
		assertEquals("user_not_active", expect(() -> impl.updateProfile(1L, profile())).getCode());
	}

	@Test
	void updateProfile_usernameConflict() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		when(userRepo.existsByUsernameAndIdNot("nuovo", 1L)).thenReturn(true);
		UserProfileReq r = profile();
		r.setUsername("nuovo");
		assertEquals("user_username_exists", expect(() -> impl.updateProfile(1L, r)).getCode());
	}

	@Test
	void updateProfile_emailConflict() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		when(userRepo.existsByEmailAndIdNot("nuova@x.com", 1L)).thenReturn(true);
		UserProfileReq r = profile();
		r.setEmail("nuova@x.com");
		assertEquals("user_email_exists", expect(() -> impl.updateProfile(1L, r)).getCode());
	}

	@Test
	void updateProfile_addressIncomplete_throws() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		UserProfileReq r = profile();
		r.setStreet("Via Roma"); // solo la via, resto mancante e nessun indirizzo esistente
		assertEquals("user_address_incomplete", expect(() -> impl.updateProfile(1L, r)).getCode());
	}

	@Test
	void updateProfile_success_updatesFieldsAndAddress() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		when(userRepo.existsByUsernameAndIdNot(anyString(), eq(1L))).thenReturn(false);
		when(userRepo.existsByEmailAndIdNot(anyString(), eq(1L))).thenReturn(false);

		UserProfileReq r = profile();
		r.setUsername(" mario ");
		r.setEmail(" mario@x.com ");
		r.setFirstName(" Mario ");
		r.setLastName(" Rossi ");
		r.setPhone(" 333 ");
		r.setStreet(" Via Po 1 ");
		r.setCity(" Torino ");
		r.setZipCode(" 10100 ");
		r.setProvince(" to ");

		var dto = impl.updateProfile(1L, r);
		assertEquals("mario", dto.getUsername());
		verify(userRepo).save(any(User.class));
	}

	/* ---------- changePassword ---------- */

	@Test
	void changePassword_wrongCurrent_throws() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		when(passwordEncoder.matches("vecchia", "HASH")).thenReturn(false);
		UserPasswordReq r = new UserPasswordReq();
		r.setCurrentPassword("vecchia");
		r.setNewPassword("nuova");
		assertEquals("user_password_wrong", expect(() -> impl.changePassword(1L, r)).getCode());
	}

	@Test
	void changePassword_sameAsOld_throws() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		when(passwordEncoder.matches("vecchia", "HASH")).thenReturn(true);
		when(passwordEncoder.matches("vecchia2", "HASH")).thenReturn(true); // la nuova coincide
		UserPasswordReq r = new UserPasswordReq();
		r.setCurrentPassword("vecchia");
		r.setNewPassword("vecchia2");
		assertEquals("user_password_same", expect(() -> impl.changePassword(1L, r)).getCode());
	}

	@Test
	void changePassword_success() {
		when(userRepo.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));
		when(passwordEncoder.matches("vecchia", "HASH")).thenReturn(true);
		when(passwordEncoder.matches("nuova", "HASH")).thenReturn(false);
		when(passwordEncoder.encode("nuova")).thenReturn("NEWHASH");
		UserPasswordReq r = new UserPasswordReq();
		r.setCurrentPassword("vecchia");
		r.setNewPassword("nuova");
		impl.changePassword(1L, r);
		verify(passwordEncoder).encode("nuova");
		verify(userRepo).save(any(User.class));
	}

	/* ---------- deactivate ---------- */

	@Test
	void deactivate_clearsCartAndMarksDeleted() {
		User u = user(1L, UserStatus.ACTIVE);
		when(userRepo.findById(1L)).thenReturn(Optional.of(u));
		impl.deactivateOwnAccount(1L);
		verify(cartRepo).deleteByUserId(1L);
		assertEquals(UserStatus.DELETED, u.getStatus());
	}

	/* ---------- listAll ---------- */

	@Test
	void listAll_fourBranches() {
		when(userRepo.findByRoleAndStatus(UserRole.USER, UserStatus.ACTIVE)).thenReturn(List.of(user(1L, UserStatus.ACTIVE)));
		when(userRepo.findByRole(UserRole.USER)).thenReturn(List.of(user(1L, UserStatus.ACTIVE)));
		when(userRepo.findByStatus(UserStatus.ACTIVE)).thenReturn(List.of(user(1L, UserStatus.ACTIVE)));
		when(userRepo.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(user(1L, UserStatus.ACTIVE), user(2L, UserStatus.ACTIVE)));

		assertEquals(1, impl.listAll(UserRole.USER, UserStatus.ACTIVE).size());
		assertEquals(1, impl.listAll(UserRole.USER, null).size());
		assertEquals(1, impl.listAll(null, UserStatus.ACTIVE).size());
		assertEquals(2, impl.listAll(null, null).size());
	}

	/* ---------- updateStatus / updateRole ---------- */

	@Test
	void updateStatus_self_conflict() {
		assertEquals("user_self_status_change_not_allowed",
				expect(() -> impl.updateStatus(1L, UserStatus.DISABLED, 1L)).getCode());
	}

	@Test
	void updateStatus_alreadyDeleted_conflict() {
		when(userRepo.findById(2L)).thenReturn(Optional.of(user(2L, UserStatus.DELETED)));
		assertEquals("user_already_deleted",
				expect(() -> impl.updateStatus(2L, UserStatus.ACTIVE, 1L)).getCode());
	}

	@Test
	void updateStatus_success() {
		when(userRepo.findById(2L)).thenReturn(Optional.of(user(2L, UserStatus.ACTIVE)));
		assertEquals(UserStatus.DISABLED, impl.updateStatus(2L, UserStatus.DISABLED, 1L).getStatus());
	}

	@Test
	void updateRole_self_conflict() {
		assertEquals("user_self_role_change_not_allowed",
				expect(() -> impl.updateRole(1L, UserRole.ADMIN, 1L)).getCode());
	}

	@Test
	void updateRole_alreadyDeleted_conflict() {
		when(userRepo.findById(2L)).thenReturn(Optional.of(user(2L, UserStatus.DELETED)));
		assertEquals("user_already_deleted",
				expect(() -> impl.updateRole(2L, UserRole.ADMIN, 1L)).getCode());
	}

	@Test
	void updateRole_success() {
		when(userRepo.findById(2L)).thenReturn(Optional.of(user(2L, UserStatus.ACTIVE)));
		assertEquals(UserRole.ADMIN, impl.updateRole(2L, UserRole.ADMIN, 1L).getRole());
	}

	@Test
	void getById_notFound_404() {
		when(userRepo.findById(9L)).thenReturn(Optional.empty());
		assertEquals("user_not_found", expect(() -> impl.getById(9L)).getCode());
	}

	@Test
	void updateStatus_restore_withinLimit() {
		ReflectionTestUtils.setField(impl, "restoreDays", 15);
		User u = user(2L, UserStatus.DELETED);
		u.setDeletedAt(Instant.now().minus(14, ChronoUnit.DAYS));
		when(userRepo.findById(2L)).thenReturn(Optional.of(u));
		assertEquals(UserStatus.ACTIVE, impl.updateStatus(2L, UserStatus.ACTIVE, 1L).getStatus());
		assertNull(u.getDeletedAt());
	}

	@Test
	void updateStatus_restore_tooLate_conflict() {
		ReflectionTestUtils.setField(impl, "restoreDays", 15);
		User u = user(2L, UserStatus.DELETED);
		u.setDeletedAt(Instant.now().minus(16, ChronoUnit.DAYS));
		when(userRepo.findById(2L)).thenReturn(Optional.of(u));
		assertEquals("user_already_deleted",
				expect(() -> impl.updateStatus(2L, UserStatus.ACTIVE, 1L)).getCode());
	}

	@Test
	void anonymizeExpired_removesPersonalData() {
		User u = user(2L, UserStatus.DELETED);
		u.setDeletedAt(Instant.now().minus(16, ChronoUnit.DAYS));
		when(userRepo.findByStatusAndDeletedAtBefore(any(), any())).thenReturn(List.of(u));
		assertEquals(1, impl.anonymizeExpired());
		verify(requestRepo).deleteByUserId(2L);
		assertEquals("deleted_2", u.getUsername());
		assertEquals("deleted_2@example.invalid", u.getEmail());
		assertEquals("Anonimizzato", u.getLastName());
		assertNull(u.getDeletedAt());
	}
}
