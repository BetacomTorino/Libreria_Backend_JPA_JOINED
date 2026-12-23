package com.betacom.be.services.implementations;

import java.time.Instant;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.be.DTO.input.LoginReq;
import com.betacom.be.DTO.input.UserReq;
import com.betacom.be.DTO.output.LoginDTO;
import com.betacom.be.DTO.output.LoginResult;
import com.betacom.be.DTO.output.UserDTO;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.mapper.UserMap;
import com.betacom.be.models.Address;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.security.JwtService;
import com.betacom.be.services.interfaces.IAuthServices;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthImpl implements IAuthServices {

	private final AuthenticationManager authenticationManager;
	private final IUserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	@Override
	@Transactional
	public UserDTO register(UserReq req) {
		if (userRepository.existsByUsername(req.getUsername())) {
			throw new IllegalArgumentException("user-username-exists");
		}
		if (userRepository.existsByEmail(req.getEmail())) {
			throw new IllegalArgumentException("user-email-exists");
		}

		User user = new User();
		user.setUsername(req.getUsername());
		user.setEmail(req.getEmail());
		user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
		user.setFirstName(req.getFirstName());
		user.setLastName(req.getLastName());
		user.setPhone(req.getPhone());
		user.setAddress(new Address(
				req.getStreet(),
				req.getCity(),
				req.getZipCode(),
				req.getProvince()
		));
		// Ruolo e stato forzati lato server per impedire privilege escalation
		user.setRole(UserRole.USER);
		user.setStatus(UserStatus.ACTIVE);
		user.setCreatedAt(Instant.now());

		User saved = userRepository.save(user);
		return UserMap.buildUserDTO(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public LoginResult login(LoginReq req) {
		authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword())
		);

		User user = userRepository
				.findByUsername(req.getUsername())
				.orElseThrow(() -> new UsernameNotFoundException("user-not-found"));

		String accessToken = jwtService.generateAccessToken(user);
		String refreshToken = jwtService.generateRefreshToken(user);

		LoginDTO dto = LoginDTO.builder()
				.accessToken(accessToken)
				.tokenType("Bearer")
				.build();

		return new LoginResult(dto, refreshToken);
	}

	@Override
	@Transactional(readOnly = true)
	public LoginDTO refresh(String refreshToken) {
		if (refreshToken == null || refreshToken.isBlank()) {
			throw new IllegalArgumentException("refresh-token-missing");
		}

		Long userId = Long.valueOf(jwtService.validateRefreshToken(refreshToken));

		User user = userRepository
				.findById(userId)
				.orElseThrow(() -> new UsernameNotFoundException("user-not-found"));

		if (user.getStatus() == UserStatus.DELETED) {
			throw new DisabledException("user-not-active");
		}

		String accessToken = jwtService.generateAccessToken(user);

		return LoginDTO.builder()
				.accessToken(accessToken)
				.tokenType("Bearer")
				.build();
	}

	@Override
	@Transactional(readOnly = true)
	public UserDTO me(Long userId) {
		User user = userRepository
				.findById(userId)
				.orElseThrow(() -> new UsernameNotFoundException("user-not-found"));
		return UserMap.buildUserDTO(user);
	}
}