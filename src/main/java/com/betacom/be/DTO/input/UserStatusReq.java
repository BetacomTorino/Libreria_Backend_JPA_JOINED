package com.betacom.be.DTO.input;

import com.betacom.be.enums.UserStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class UserStatusReq {

	@NotNull(message = "user_status_required")
	private UserStatus status;
}