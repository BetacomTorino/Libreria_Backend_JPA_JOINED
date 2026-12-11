package com.betacom.be.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.models.User;
import java.util.List;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;




public interface IUserRepository extends JpaRepository<User, Long> {
	//login: cerca l'utente per username
	Optional<User>  findByUsername(String username);
	
	// registrazione: username e email devono essere unici
	boolean eexistsByUserName(String username);
	boolean eexistsByEmail(String email);
	
	//modifica profilo: unici,ma escludono l'utente stesso
	boolean existsByUsernameAndIdNot(String username, Long id);
	boolean existsByEmailandIdNot(String email,Long id);
	
	//admin elenco utenti filtrato
	List<User> findByRole(UserRole role);
	List<User> findByStatus(UserStatus status);
}
