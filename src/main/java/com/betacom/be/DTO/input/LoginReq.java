package com.betacom.be.DTO.input;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(exclude = "password")
public class LoginReq {

	@NotBlank(message = "login-no-username")
	private String username;

	@NotBlank(message = "login-no-password")
	private String password;
}