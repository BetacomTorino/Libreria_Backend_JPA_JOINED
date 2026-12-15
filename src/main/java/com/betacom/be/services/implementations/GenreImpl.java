package com.betacom.be.services.implementations;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.GenreReq;
import com.betacom.be.DTO.output.GenreDTO;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.GenreMap;
import com.betacom.be.models.Genre;
import com.betacom.be.repositories.IGenreRepository;
import com.betacom.be.services.interfaces.IGenreServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class GenreImpl implements IGenreServices {

	private final IGenreRepository genreRepository;

	@Override
	@Transactional(readOnly = true)
	public List<GenreDTO> list() {
		return GenreMap.buildGenreDTOList(genreRepository.findAllByOrderByNameAsc());
	}

	@Override
	@Transactional(readOnly = true)
	public GenreDTO getById(Long id) {
		return GenreMap.buildGenreDTO(findGenre(id));
	}

	@Override
	@Transactional
	public GenreDTO create(GenreReq req) {
		String name = req.getName().trim();
		if (genreRepository.existsByNameIgnoreCase(name))
			throw LibreriaException.conflict("genre_already_exists");

		Genre genre = new Genre();
		genre.setName(name);
		Genre saved = genreRepository.save(genre);

		log.debug("creato genere {} '{}'", saved.getId(), saved.getName());
		return GenreMap.buildGenreDTO(saved);
	}

	@Override
	@Transactional
	public GenreDTO update(GenreReq req) {
		Genre genre = findGenre(req.getId());

		String name = req.getName().trim();
		if (genreRepository.existsByNameIgnoreCaseAndIdNot(name, genre.getId()))
			throw LibreriaException.conflict("genre_already_exists");

		genre.setName(name);   // niente save(): l'entita' e' gestita, Hibernate salva da solo al commit

		log.debug("modificato genere {} -> '{}'", genre.getId(), genre.getName());
		return GenreMap.buildGenreDTO(genre);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Genre genre = findGenre(id);
		if (genreRepository.hasBooks(id))
			throw LibreriaException.conflict("genre_in_use");

		genreRepository.delete(genre);
		log.debug("eliminato genere {}", id);
	}

	private Genre findGenre(Long id) {
		return genreRepository.findById(id)
				.orElseThrow(() -> LibreriaException.notFound("genre_not_found"));
	}
}
