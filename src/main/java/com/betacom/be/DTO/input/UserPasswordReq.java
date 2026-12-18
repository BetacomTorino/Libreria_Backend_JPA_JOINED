package com.betacom.be.DTO.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(exclude = { "currentPassword", "newPassword" })
public class UserPasswordReq {

	@NotBlank(message = "user_current_password_required")
	private String currentPassword;

	@NotBlank(message = "user_new_password_required")
	@Size(min = 8, max = 72, message = "user-password-size")
	@Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{8,72}$",
	         message = "user-password-weak")
	private String newPassword;
}