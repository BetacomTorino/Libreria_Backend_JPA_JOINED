package com.betacom.be.mapper;

import java.util.List;

import com.betacom.be.DTO.output.LanguageDTO;
import com.betacom.be.models.Language;

public class LanguageMap {
	
	public static List<LanguageDTO> buildLanguageDTO(List<Language> langs) {
		return langs.stream()
				.map(lang -> buildLanguageDTO(lang))
				.toList();
	}
	
	public static LanguageDTO buildLanguageDTO(Language lang) {
		return LanguageDTO.builder()
				.id(lang.getId())
				.lang(lang.getLang())
				.build();
	}
}
