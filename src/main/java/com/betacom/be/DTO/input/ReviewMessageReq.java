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

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewMessageReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "ReviewMessage_id_NotNull")
	private Long id;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "ReviewMessage_text_NotBlank")
	@Size(max = 2000, groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "ReviewMessage_text_Size")
	private String text;
}