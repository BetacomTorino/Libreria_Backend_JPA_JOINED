package com.betacom.be.DTO.input;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class ReviewReq {

	@NotNull(groups = ValidationGroup.Update.class, message = "review-no-id")
	private Long id;

	@NotNull(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "review-no-rating")
	@Min(value = 1, groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "review-rating-invalid")
	@Max(value = 5, groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "review-rating-invalid")
	private Short rating;

	@NotBlank(groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "review-no-text")
	@Size(max = 2000, groups = {ValidationGroup.Create.class, ValidationGroup.Update.class}, message = "review-text-too-long")
	private String text;
}