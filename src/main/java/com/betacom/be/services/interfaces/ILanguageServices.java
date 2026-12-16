package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.LanguageReq;
import com.betacom.be.DTO.output.LanguageDTO;

public interface ILanguageServices {

	List<LanguageDTO> list();

	LanguageDTO getById(Long id);

	LanguageDTO create(LanguageReq req);

	LanguageDTO update(LanguageReq req);

	void delete(Long id);
}