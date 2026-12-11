package com.betacom.be.mapper;

import java.util.List;

import com.betacom.be.DTO.output.CategoryDTO;
import com.betacom.be.models.Category;

public class CategoryMap {
	public static List<CategoryDTO> buildCategoryDTO(List<Category> categories) {
		return categories.stream()
				.map(cat -> buildCategoryDTO(cat))
				.toList();
	}
	
	public static CategoryDTO buildCategoryDTO(Category cat) {
		return CategoryDTO.builder()
				.id(cat.getId())
				.name(cat.getName())
				.build();
	}
}
