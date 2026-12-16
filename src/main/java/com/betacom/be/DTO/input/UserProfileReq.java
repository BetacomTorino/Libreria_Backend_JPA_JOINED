package com.betacom.be.DTO.input;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class UserProfileReq {

	@Size(min = 3, max = 50, message = "user-username-size")
	private String username;

	@Email(message = "user-email-invalid")
	private String email;

	@Size(min = 1, max = 100, message = "user-first-name-size")
	private String firstName;

	@Size(min = 1, max = 100, message = "user-last-name-size")
	private String lastName;

	@Pattern(regexp = "^[0-9+ ]{6,20}$", message = "user-phone-invalid")
	private String phone;

	@Size(min = 1, max = 255, message = "user-street-size")
	private String street;

	@Size(min = 1, max = 255, message = "user-city-size")
	private String city;

	@Pattern(regexp = "^[0-9]{5}$", message = "user-zip-code-invalid")
	private String zipCode;

	@Pattern(regexp = "^[A-Za-z]{2}$", message = "user-province-invalid")
	private String province;
}