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
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IUserServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserImpl implements IUserServices {

	private final IUserRepository userRepo;
	private final ICartItemRepository cartRepo;
	private final PasswordEncoder passwordEncoder;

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
		cartRepo.deleteByUserId(userId);
		user.setStatus(UserStatus.DELETED);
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
			throw LibreriaException.conflict("user_already_deleted");
		}
		user.setStatus(status);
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