package com.betacom.be.services.implementations;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.LanguageReq;
import com.betacom.be.DTO.output.LanguageDTO;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.LanguageMap;
import com.betacom.be.models.Language;
import com.betacom.be.repositories.ILanguageRepository;
import com.betacom.be.services.interfaces.ILanguageServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class LanguageImpl implements ILanguageServices {

	private final ILanguageRepository languageRepository;

	@Override
	@Transactional(readOnly = true)
	public List<LanguageDTO> list() {
		return LanguageMap.buildLanguageDTO(languageRepository.findAllByOrderByLangAsc());
	}

	@Override
	@Transactional(readOnly = true)
	public LanguageDTO getById(Long id) {
		return LanguageMap.buildLanguageDTO(findLanguage(id));
	}

	@Override
	@Transactional
	public LanguageDTO create(LanguageReq req) {
		String lang = req.getLang().trim();
		if (languageRepository.existsByLangIgnoreCase(lang))
			throw LibreriaException.conflict("language_already_exists");

		Language language = new Language();
		language.setLang(lang);
		Language saved = languageRepository.save(language);

		log.debug("creata lingua {} '{}'", saved.getId(), saved.getLang());
		return LanguageMap.buildLanguageDTO(saved);
	}

	@Override
	@Transactional
	public LanguageDTO update(LanguageReq req) {
		Language language = findLanguage(req.getId());

		String lang = req.getLang().trim();
		if (languageRepository.existsByLangIgnoreCaseAndIdNot(lang, language.getId()))
			throw LibreriaException.conflict("language_already_exists");

		language.setLang(lang);   // niente save(): l'entita' e' gestita, Hibernate salva da solo al commit

		log.debug("modificata lingua {} -> '{}'", language.getId(), language.getLang());
		return LanguageMap.buildLanguageDTO(language);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Language language = findLanguage(id);
		if (languageRepository.hasBooks(id))
			throw LibreriaException.conflict("language_in_use");

		languageRepository.delete(language);
		log.debug("eliminata lingua {}", id);
	}

	private Language findLanguage(Long id) {
		return languageRepository.findById(id)
				.orElseThrow(() -> LibreriaException.notFound("language_not_found"));
	}
}