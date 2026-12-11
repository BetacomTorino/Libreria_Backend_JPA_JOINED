package com.betacom.be.mapper;

import java.time.ZoneOffset;
import java.util.List;

import com.betacom.be.DTO.output.UserDTO;
import com.betacom.be.enums.UserRole;
import com.betacom.be.models.Address;
import com.betacom.be.models.User;
public final class UserMap {
	private UserMap() {
		
	}
	
	private static List<UserDTO> buildUserDTO(List<User> lU){
		return lU.stream()
				.map(u -> buildUserDTO(u))
				.toList();
		
	}
	public static UserDTO buildUserDTO(User u) {
		Address a = u.getAddress(); //può essere null
		
		return UserDTO.builder()
				.id(u.getId())
				.username(u.getUsername())
				.email(u.getEmail())
				.firstName(u.getFirstName())
				.lastName(u.getLastName())
				.phone(u.getPhone())
				.photoPath(u.getPhotoPath())
				.street(a == null ? null : a.getStreet())
				.city(a== null ? null : a.getCity())
				.zipCode(a == null ? null : a.getZipCode())
				.province(a== null ? null : a.getProvince())
				.role(u.getRole())
				.status(u.getStatus())
				.createdAt(u.getCreatedAt() == null ? null : u.getCreatedAt().atOffset(ZoneOffset.UTC))
				
				.build();
	}

}
