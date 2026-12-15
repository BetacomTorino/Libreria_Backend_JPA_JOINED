package com.betacom.be.exceptions;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Legge i testi da messages.properties (e messages_xx.properties per le altre lingue). */
@Slf4j
@RequiredArgsConstructor
@Service
public class SystemMessageImpl implements ISystemMessageServices {

	private final MessageSource messageSource;

	@Value("${lang:IT}")
	private String lang;

	@Override
	public String get(String code) {
		if (code == null || code.isBlank())
			return code;

		String msg = messageSource.getMessage(code, null, null, Locale.forLanguageTag(lang));
		if (msg == null) {
			log.warn("Messaggio mancante: lang={} code={}", lang, code);
			return code;
		}
		return msg;
	}
}