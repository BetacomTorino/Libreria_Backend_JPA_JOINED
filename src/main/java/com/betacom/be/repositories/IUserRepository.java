package com.betacom.be.repositories;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.models.User;




public interface IUserRepository extends JpaRepository<User, Long> {
	//login: cerca l'utente per username
	Optional<User>  findByUsername(String username);
	
	// registrazione: username e email devono essere unici
	boolean existsByUsername(String username);
	boolean existsByEmail(String email);
	
	//modifica profilo: unici,ma escludono l'utente stesso
	boolean existsByUsernameAndIdNot(String username, Long id);
	boolean existsByEmailAndIdNot(String email,Long id);
	
	//admin elenco utenti filtrato
	List<User> findByRole(UserRole role);
	List<User> findByStatus(UserStatus status);
	List<User> findByRoleAndStatus(UserRole role, UserStatus status);
	List<User> findAllByOrderByCreatedAtDesc();
	//account eliminati prima di una certa data: da anonimizzare
	List<User> findByStatusAndDeletedAtBefore(UserStatus status, Instant limit);
	//statistiche: utenti esclusi quelli in un certo stato
	long countByStatusNot(UserStatus status);
}
