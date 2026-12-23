package com.betacom.be.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import com.betacom.be.models.User;

@Service
public class JwtService {

	private final JwtEncoder jwtEncoder;
	private final JwtDecoder refreshJwtDecoder;

	@Value("${jwt.issuer:libreria-backend}")
	private String issuer;

	@Value("${jwt.expiration-minutes:60}")
	private long expirationMinutes;

	@Value("${jwt.refresh-expiration-days:7}")
	private long refreshExpirationDays;

	public JwtService(
			JwtEncoder jwtEncoder,
			@Qualifier("refreshJwtDecoder") JwtDecoder refreshJwtDecoder) {
		this.jwtEncoder = jwtEncoder;
		this.refreshJwtDecoder = refreshJwtDecoder;
	}

	public String generateAccessToken(User user) {
		Instant now = Instant.now();

		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.issuedAt(now)
				.expiresAt(now.plus(expirationMinutes, ChronoUnit.MINUTES))
				.subject(user.getUsername())
				.claim("userId", user.getId())
				.claim("role", user.getRole().name())
				.claim("status", user.getStatus().name())
				.claim("type", "access")
				.build();

		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public String generateRefreshToken(User user) {
		Instant now = Instant.now();

		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.issuedAt(now)
				.expiresAt(now.plus(refreshExpirationDays, ChronoUnit.DAYS))
				// l'id, non lo username: lo username si puo' cambiare e passare a un altro account
				.subject(user.getId().toString())
				.claim("type", "refresh")
				.build();

		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public String validateRefreshToken(String token) {
		try {
			Jwt jwt = refreshJwtDecoder.decode(token);
			return jwt.getSubject();
		} catch (JwtException e) {
			throw new IllegalArgumentException("refresh-token-invalid");
		}
	}
}