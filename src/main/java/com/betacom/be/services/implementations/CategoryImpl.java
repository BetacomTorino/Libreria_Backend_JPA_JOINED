package com.betacom.be.services.implementations;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.CategoryReq;
import com.betacom.be.DTO.output.CategoryDTO;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.CategoryMap;
import com.betacom.be.models.Category;
import com.betacom.be.repositories.ICategoryRepository;
import com.betacom.be.services.interfaces.ICategoryServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class CategoryImpl implements ICategoryServices {

	private final ICategoryRepository categoryRepository;

	@Override
	@Transactional(readOnly = true)
	public List<CategoryDTO> list() {
		return CategoryMap.buildCategoryDTO(categoryRepository.findAllByOrderByNameAsc());
	}

	@Override
	@Transactional(readOnly = true)
	public CategoryDTO getById(Long id) {
		return CategoryMap.buildCategoryDTO(findCategory(id));
	}

	@Override
	@Transactional
	public CategoryDTO create(CategoryReq req) {
		String name = req.getName().trim();
		if (categoryRepository.existsByNameIgnoreCase(name))
			throw LibreriaException.conflict("category_already_exists");

		Category category = new Category();
		category.setName(name);
		Category saved = categoryRepository.save(category);

		log.debug("creata categoria {} '{}'", saved.getId(), saved.getName());
		return CategoryMap.buildCategoryDTO(saved);
	}

	@Override
	@Transactional
	public CategoryDTO update(CategoryReq req) {
		Category category = findCategory(req.getId());

		String name = req.getName().trim();
		if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, category.getId()))
			throw LibreriaException.conflict("category_already_exists");

		category.setName(name);   // niente save(): l'entita' e' gestita, Hibernate salva da solo al commit

		log.debug("modificata categoria {} -> '{}'", category.getId(), category.getName());
		return CategoryMap.buildCategoryDTO(category);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Category category = findCategory(id);
		if (categoryRepository.hasBooks(id))
			throw LibreriaException.conflict("category_in_use");

		categoryRepository.delete(category);
		log.debug("eliminata categoria {}", id);
	}

	private Category findCategory(Long id) {
		return categoryRepository.findById(id)
				.orElseThrow(() -> LibreriaException.notFound("category_not_found"));
	}
}