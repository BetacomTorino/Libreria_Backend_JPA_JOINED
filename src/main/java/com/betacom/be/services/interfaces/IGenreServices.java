package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.GenreReq;
import com.betacom.be.DTO.output.GenreDTO;

public interface IGenreServices {

	List<GenreDTO> list();

	GenreDTO getById(Long id);

	GenreDTO create(GenreReq req);

	GenreDTO update(GenreReq req);

	void delete(Long id);
}
