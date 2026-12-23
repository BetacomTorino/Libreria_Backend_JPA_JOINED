package com.betacom.be.services.implementations;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.UserPasswordReq;
import com.betacom.be.DTO.input.UserProfileReq;
import com.betacom.be.DTO.output.UserDTO;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.UserMap;
import com.betacom.be.models.Address;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRequestRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IUserServices;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import com.betacom.be.repositories.IAuthorRequestRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserImpl implements IUserServices {

	private final IUserRepository userRepo;
	private final ICartItemRepository cartRepo;
	private final PasswordEncoder passwordEncoder;
	private final IAuthorRequestRepository requestRepo;

	/** Giorni in cui un account eliminato si puo' ancora recuperare. */
	@Value("${user.restore-days:15}")
	private int restoreDays;

	/* ===================== UTENTE ===================== */

	@Override
	@Transactional(readOnly = true)
	public UserDTO getProfile(Long userId) {
		return UserMap.buildUserDTO(findUser(userId));
	}

	@Override
	@Transactional
	public UserDTO updateProfile(Long userId, UserProfileReq req) {
		log.debug("updateProfile utente {}: {}", userId, req);
		User user = findActiveUser(userId);

		if (req.getUsername() != null) {
			String username = req.getUsername().trim();
			if (userRepo.existsByUsernameAndIdNot(username, userId)) {
				throw LibreriaException.conflict("user_username_exists");
			}
			user.setUsername(username);
		}

		if (req.getEmail() != null) {
			String email = req.getEmail().trim();
			if (userRepo.existsByEmailAndIdNot(email, userId)) {
				throw LibreriaException.conflict("user_email_exists");
			}
			user.setEmail(email);
		}

		if (req.getFirstName() != null) {
			user.setFirstName(req.getFirstName().trim());
		}

		if (req.getLastName() != null) {
			user.setLastName(req.getLastName().trim());
		}

		if (req.getPhone() != null) {
			user.setPhone(req.getPhone().trim());
		}

		if (hasAnyAddressField(req)) {
			Address current = user.getAddress();
			Address updated = new Address(
					req.getStreet() != null ? req.getStreet().trim() : (current == null ? null : current.getStreet()),
					req.getCity() != null ? req.getCity().trim() : (current == null ? null : current.getCity()),
					req.getZipCode() != null ? req.getZipCode().trim() : (current == null ? null : current.getZipCode()),
					req.getProvince() != null ? req.getProvince().trim().toUpperCase()
							: (current == null ? null : current.getProvince())
			);

			if (isBlank(updated.getStreet()) || isBlank(updated.getCity())
					|| isBlank(updated.getZipCode()) || isBlank(updated.getProvince())) {
				throw new LibreriaException("user_address_incomplete");
			}
			user.setAddress(updated);
		}

		User saved = userRepo.save(user);
		return UserMap.buildUserDTO(saved);
	}

	@Override
	@Transactional
	public void changePassword(Long userId, UserPasswordReq req) {
		log.debug("changePassword utente {}", userId);
		User user = findActiveUser(userId);

		if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
			throw new LibreriaException("user_password_wrong");
		}
		if (passwordEncoder.matches(req.getNewPassword(), user.getPasswordHash())) {
			throw new LibreriaException("user_password_same");
		}

		user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
		userRepo.save(user);
	}

	@Override
	@Transactional
	public void deactivateOwnAccount(Long userId) {
		log.debug("deactivateOwnAccount utente {}", userId);
		User user = findActiveUser(userId);
		// solo un altro admin puo' eliminare un admin: cosi' ne resta sempre almeno uno
		if (user.getRole() == UserRole.ADMIN) {
			throw LibreriaException.conflict("user_admin_self_delete_not_allowed");
		}
		markDeleted(user);
		userRepo.save(user);
	}

	/* ===================== ADMIN ===================== */

	@Override
	@Transactional(readOnly = true)
	public List<UserDTO> listAll(UserRole role, UserStatus status) {
		List<User> users;
		if (role != null && status != null) {
			users = userRepo.findByRoleAndStatus(role, status);
		} else if (role != null) {
			users = userRepo.findByRole(role);
		} else if (status != null) {
			users = userRepo.findByStatus(status);
		} else {
			users = userRepo.findAllByOrderByCreatedAtDesc();
		}
		return UserMap.buildUserDTO(users);
	}

	@Override
	@Transactional(readOnly = true)
	public UserDTO getById(Long id) {
		return UserMap.buildUserDTO(findUser(id));
	}

	@Override
	@Transactional
	public UserDTO updateStatus(Long id, UserStatus status, Long adminId) {
		log.debug("updateStatus utente {} -> {} (admin {})", id, status, adminId);
		if (id.equals(adminId)) {
			throw LibreriaException.conflict("user_self_status_change_not_allowed");
		}
		User user = findUser(id);
		if (user.getStatus() == UserStatus.DELETED) {
			// unico passaggio possibile: il recupero, entro restoreDays giorni
			if (status != UserStatus.ACTIVE || !isRestorable(user)) {
				throw LibreriaException.conflict("user_already_deleted");
			}
			user.setDeletedAt(null);
		}
		if (status == UserStatus.DELETED) {
			markDeleted(user);
		} else {
			user.setStatus(status);
		}
		return UserMap.buildUserDTO(userRepo.save(user));
	}

	@Override
	@Transactional
	public UserDTO updateRole(Long id, UserRole role, Long adminId) {
		log.debug("updateRole utente {} -> {} (admin {})", id, role, adminId);
		if (id.equals(adminId)) {
			throw LibreriaException.conflict("user_self_role_change_not_allowed");
		}
		User user = findUser(id);
		if (user.getStatus() == UserStatus.DELETED) {
			throw LibreriaException.conflict("user_already_deleted");
		}
		user.setRole(role);
		return UserMap.buildUserDTO(userRepo.save(user));
	}

	/* ===================== JOB ===================== */

	@Override
	@Transactional
	public int anonymizeExpired() {
		List<User> expired = userRepo.findByStatusAndDeletedAtBefore(UserStatus.DELETED, restoreLimit());
		expired.forEach(this::anonymize);
		if (!expired.isEmpty()) {
			log.info("anonymizeExpired: anonimizzati {} account", expired.size());
		}
		return expired.size();
	}

	/** Eliminazione: i dati restano, cosi' l'admin puo' ripristinare l'account. */
	private void markDeleted(User user) {
		cartRepo.deleteByUserId(user.getId());
		user.setStatus(UserStatus.DELETED);
		user.setDeletedAt(Instant.now());
	}

	/** Chi e' stato eliminato prima di questo istante non si recupera piu'. */
	private Instant restoreLimit() {
		return Instant.now().minus(restoreDays, ChronoUnit.DAYS);
	}

	/** deletedAt e' null se l'account e' gia' stato anonimizzato. */
	private boolean isRestorable(User user) {
		return user.getDeletedAt() != null && !user.getDeletedAt().isBefore(restoreLimit());
	}

	/**
	 * RB-USR-2: l'account non si cancella, perche' ordini, noleggi e recensioni lo usano;
	 * si tolgono i dati personali. Stessi valori dell'utente 8 in data.sql.
	 */
	private void anonymize(User user) {
		Long id = user.getId();

		// contengono la biografia, e una richiesta PENDING non deve poter essere approvata
		requestRepo.deleteByUserId(id);
		// la scheda autore resta (e' pubblica e ha i suoi libri) ma torna senza account
		if (user.getAuthor() != null) {
			user.getAuthor().setUser(null);
		}

		// username ed email sono unici e obbligatori: l'id li rende diversi per ogni account
		user.setUsername("deleted_" + id);
		user.setEmail("deleted_" + id + "@example.invalid");
		// non e' un hash BCrypt, quindi nessuna password puo' corrispondere
		user.setPasswordHash("!ACCOUNT_DELETED!");
		user.setFirstName("Utente");
		user.setLastName("Anonimizzato");
		user.setPhone(null);
		user.setPhotoPath(null);
		user.setAddress(null);
		user.setDeletedAt(null); // non piu' recuperabile
	}

	/* ===================== METODI DI SUPPORTO ===================== */

	private User findUser(Long id) {
		return userRepo.findById(id)
				.orElseThrow(() -> LibreriaException.notFound("user_not_found"));
	}

	private User findActiveUser(Long id) {
		User user = findUser(id);
		if (user.getStatus() != UserStatus.ACTIVE) {
			throw LibreriaException.forbidden("user_not_active");
		}
		return user;
	}

	private boolean hasAnyAddressField(UserProfileReq req) {
		return req.getStreet() != null || req.getCity() != null
				|| req.getZipCode() != null || req.getProvince() != null;
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}