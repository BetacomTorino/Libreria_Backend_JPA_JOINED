package com.betacom.be.DTO.input;

import com.betacom.be.enums.UserRole;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class UserRoleReq {

	@NotNull(message = "user_role_required")
	private UserRole role;
}