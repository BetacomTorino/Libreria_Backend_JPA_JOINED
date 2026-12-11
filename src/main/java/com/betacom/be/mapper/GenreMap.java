package com.betacom.be.mapper;

import java.util.List;

import com.betacom.be.DTO.output.GenreDTO;
import com.betacom.be.models.Genre;

/** Conversione Genre -> GenreDTO. */
public final class GenreMap {

	private GenreMap() {
	}

	public static GenreDTO buildGenreDTO(Genre g) {
		return GenreDTO.builder()
				.id(g.getId())
				.name(g.getName())
				.build();
	}

	public static List<GenreDTO> buildGenreDTOList(List<Genre> genres) {
		return genres.stream()
				.map(GenreMap::buildGenreDTO)
				.toList();
	}
}