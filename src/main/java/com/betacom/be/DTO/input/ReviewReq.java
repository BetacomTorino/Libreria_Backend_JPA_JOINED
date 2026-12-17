package com.betacom.be.DTO.input;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "Review_id_NotNull")
	private Long id;

	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Review_rating_NotNull")
	@Min(value = 1, groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Review_rating_Min")
	@Max(value = 5, groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Review_rating_Max")
	private Short rating;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Review_text_NotBlank")
	@Size(max = 2000, groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "Review_text_Size")
	private String text;
}