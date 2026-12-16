package com.betacom.be.DTO.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Creazione/modifica di una lingua (admin). */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LanguageReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "Language_id_NotNull")
	private Long id;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Language_lang_NotBlank")
	@Size(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, max = 20, message = "Language_lang_Size")
	@Pattern(
			groups = {ValidationGroup.Create.class, ValidationGroup.Update.class},
			regexp = "^\\s*[A-Za-zÀ-ÿ]+( [A-Za-zÀ-ÿ]+)*\\s*$",
			message = "Language_lang_Pattern"
	)
	private String lang;
}