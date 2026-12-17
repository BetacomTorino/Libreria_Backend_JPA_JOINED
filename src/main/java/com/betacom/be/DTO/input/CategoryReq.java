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

/** Creazione/modifica di una categoria (admin). */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "Category_id_NotNull")
	private Long id;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Category_name_NotBlank")
	@Size(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, max = 100, message = "Category_name_Size")
	private String name;
}