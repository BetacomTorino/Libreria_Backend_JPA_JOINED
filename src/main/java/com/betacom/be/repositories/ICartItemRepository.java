package com.betacom.be.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.enums.ItemType;
import com.betacom.be.models.CartItem;

public interface ICartItemRepository extends JpaRepository<CartItem,Long> {
	//righe del carrello utente
	List<CartItem> findByUser_IdOrderByCreatedAtAsc(Long userId);
	
	//vedo se la stessa riga esiste già
	Optional<CartItem> findByUser_IdAndBook_IdAndType(Long userId, long bookId,ItemType type);
	
	//noleggio ha già una riga nel carrello
	boolean eexistsByRenewalOfRental_Id(Long rentalId);
	
	//svuota il carrello
	void deleteByUser_Id(long userId);
	

}
