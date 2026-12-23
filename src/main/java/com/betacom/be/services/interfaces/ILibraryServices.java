package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.output.LibraryItemDTO;

public interface ILibraryServices {

	/** RF-LIB-1: libri acquistati e noleggi in corso dell'utente, in ordine di titolo. */
	List<LibraryItemDTO> listByUser(Long userId);
}