package com.betacom.be.DTO.output;

import java.time.Instant;
import java.time.OffsetDateTime;

import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO {
	private long id;
	private String username;
	private String email;
	private String firstName;
	private String lastName;
	private String phone;
	private String photoPath;
	private String street;
	private String city;
	private String zipCode;
	private String province;
	private UserRole role;
	private UserStatus status;
	private OffsetDateTime createdAt;
	/** Data di eliminazione, finche' l'account si puo' recuperare. */
	private Instant deletedAt;
}
