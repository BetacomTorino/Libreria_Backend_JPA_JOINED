package com.betacom.be.DTO.input;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(exclude = "password")
public class UserReq {
	
	@NotNull(message = "user-no-id", groups = ValidationGroup.Update.class)
	private long id;
	
	@NotBlank(message = "user-no-username", groups = ValidationGroup.Create.class)
	@Size(min = 3,max = 50, message = "user-username-size", 
	      groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String username;
	
	@NotBlank(message = "user-no-email", groups = ValidationGroup.Create.class)
	@Email(message = "user-email-invalid",
	       groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String email;
	
	//password in chiaro: il service la trasforma in hash Bcrypt
	@NotBlank(message = "user-no-password", groups = ValidationGroup.Create.class)
	@Size(min = 8,max = 72, message = "user-password-size",
	      groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	@Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{8,72}$",
	         message = "user-password-weak",
	         groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String password;
	
	@NotBlank(message = "user-no-first-name", groups = ValidationGroup.Create.class)
	@Size(max = 100, message = "user-first-name-size",
	      groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String firstName;
	
	@NotBlank(message = "user-no-last-name", groups = ValidationGroup.Create.class)
	@Size(max = 100, message = "user-last-name-size",
	      groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String lastName;
	
	@NotBlank(message = "user-no-phone", groups = ValidationGroup.Create.class)
	@Pattern(regexp = "^[0-9+ ]{6,20}$", message = "user-phone-invalid",
	         groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String phone;
	
	@NotBlank(message = "user-no-street", groups = ValidationGroup.Create.class)
	@Size(max = 255, message = "user-street-size",
	      groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String street;
	
	@NotBlank(message = "user-no-city", groups = ValidationGroup.Create.class)
	@Size(max = 255, message = "user-city-size",
	      groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String city;
	
	@NotBlank(message = "user-no-zip-code", groups = ValidationGroup.Create.class)
	@Pattern(regexp = "^[0-9]{5}", message = "user-zip-code-invalid",
	         groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String zipCode;
	
	@NotBlank(message = "user-no-province", groups = ValidationGroup.Create.class)
	@Pattern(regexp = "^[A-Za-z]{2}$", message = "user-province-invalid",
	         groups = {ValidationGroup.Create.class, ValidationGroup.Update.class})
	private String province;
	
	
	
	
	
	
	
	
	
	

}