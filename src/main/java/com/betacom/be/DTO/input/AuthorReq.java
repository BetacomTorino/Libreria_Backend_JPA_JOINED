package com.betacom.be.DTO.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Creazione/modifica di una scheda autore (admin).
 * La foto si carica con un endpoint di upload a parte: qui non c'e' photoPath.
 * Il collegamento all'account (user) nasce dall'approvazione di una AuthorRequest,
 * quindi non si imposta da qui.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthorReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "Author_id_NotNull")
	private Long id;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Author_firstName_NotBlank")
	@Size(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, max = 100, message = "Author_firstName_Size")
	private String firstName;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Author_lastName_NotBlank")
	@Size(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, max = 100, message = "Author_lastName_Size")
	private String lastName;

	// facoltativa (colonna TEXT nullable)
	private String biography;
}