package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.UserPasswordReq;
import com.betacom.be.DTO.input.UserProfileReq;
import com.betacom.be.DTO.output.UserDTO;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;

public interface IUserServices {

	/* ===================== UTENTE ===================== */

	UserDTO getProfile(Long userId);

	UserDTO updateProfile(Long userId, UserProfileReq req);

	void changePassword(Long userId, UserPasswordReq req);

	void deactivateOwnAccount(Long userId);

	/* ===================== ADMIN ===================== */

	List<UserDTO> listAll(UserRole role, UserStatus status);

	UserDTO getById(Long id);

	UserDTO updateStatus(Long id, UserStatus status, Long adminId);

	UserDTO updateRole(Long id, UserRole role, Long adminId);

	/** Anonimizza gli account eliminati da piu' di user.restore-days giorni; restituisce quanti. */
	int anonymizeExpired();
}