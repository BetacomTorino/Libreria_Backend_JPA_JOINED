package com.betacom.be.DTO.input;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryReq {
	@NotNull(groups = ValidationGroup.Update.class, message = "category_id_notNull")
	private Long id;
	@NotEmpty(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "category_name_notEmpty")
	private String name;
}
