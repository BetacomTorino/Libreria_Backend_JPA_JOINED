package com.betacom.be.services.implementations;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.AuthorReq;
import com.betacom.be.DTO.output.AuthorDTO;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.AuthorMap;
import com.betacom.be.models.Author;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.services.interfaces.IAuthorServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class AuthorImpl implements IAuthorServices {

	private final IAuthorRepository authorRepository;

	/* ===================== PUBBLICO ===================== */

	@Override
	@Transactional(readOnly = true)
	public List<AuthorDTO> list() {
		return AuthorMap.buildAuthorDTOList(authorRepository.findAllByOrderByLastNameAscFirstNameAsc());
	}

	@Override
	@Transactional(readOnly = true)
	public List<AuthorDTO> search(String q) {
		return AuthorMap.buildAuthorDTOList(authorRepository.search(q));
	}

	@Override
	@Transactional(readOnly = true)
	public AuthorDTO getById(Long id) {
		return AuthorMap.buildAuthorDTO(findAuthor(id));
	}

	/* ===================== AUTORE COLLEGATO ===================== */

	@Override
	@Transactional(readOnly = true)
	public AuthorDTO getMine(Long userId) {
		Author a = authorRepository.findByUserId(userId)
				.orElseThrow(() -> LibreriaException.notFound("author_not_found"));
		return AuthorMap.buildAuthorAdminDTO(a);
	}

	/* ===================== ADMIN ===================== */

	@Override
	@Transactional(readOnly = true)
	public List<AuthorDTO> listForAdmin() {
		return AuthorMap.buildAuthorAdminDTOList(authorRepository.findAllByOrderByLastNameAscFirstNameAsc());
	}

	@Override
	@Transactional
	public AuthorDTO create(AuthorReq req) {
		Author a = new Author();
		a.setFirstName(req.getFirstName().trim());
		a.setLastName(req.getLastName().trim());
		a.setBiography(req.getBiography() != null ? req.getBiography().trim() : null);

		Author saved = authorRepository.save(a);
		log.debug("creata scheda autore {} ({} {})", saved.getId(), saved.getFirstName(), saved.getLastName());
		return AuthorMap.buildAuthorAdminDTO(saved);
	}

	@Override
	@Transactional
	public AuthorDTO update(AuthorReq req) {
		Author a = findAuthor(req.getId());
		a.setFirstName(req.getFirstName().trim());
		a.setLastName(req.getLastName().trim());
		a.setBiography(req.getBiography() != null ? req.getBiography().trim() : null);
		// niente save(): entità gestita, Hibernate salva al commit
		log.debug("modificata scheda autore {}", a.getId());
		return AuthorMap.buildAuthorAdminDTO(a);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Author a = findAuthor(id);
		if (authorRepository.hasBooks(id))
			throw LibreriaException.conflict("author_has_books");

		authorRepository.delete(a);
		log.debug("eliminata scheda autore {}", id);
	}

	/* ===================== SUPPORTO ===================== */

	private Author findAuthor(Long id) {
		return authorRepository.findById(id)
				.orElseThrow(() -> LibreriaException.notFound("author_not_found"));
	}
}
