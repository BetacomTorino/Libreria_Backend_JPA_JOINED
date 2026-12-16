package com.betacom.be.services.interfaces;

import java.util.List;

import com.betacom.be.DTO.input.CategoryReq;
import com.betacom.be.DTO.output.CategoryDTO;

public interface ICategoryServices {

	List<CategoryDTO> list();

	CategoryDTO getById(Long id);

	CategoryDTO create(CategoryReq req);

	CategoryDTO update(CategoryReq req);

	void delete(Long id);
}