package com.betacom.be.configurations;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

@Configuration
public class JwtConfig {

	@Value("${jwt.private-key:#{null}}")
	private Resource privateKeyResource;

	@Value("${jwt.public-key:#{null}}")
	private Resource publicKeyResource;

	@Value("${jwt.generate-ephemeral-keys:false}")
	private boolean generateEphemeralKeys;

	@Value("${jwt.issuer:libreria-backend}")
	private String issuer;

	@Bean
	public KeyPair rsaKeyPair() throws Exception {
		if (generateEphemeralKeys) {
			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		}

		if (privateKeyResource == null || !privateKeyResource.exists()) {
			throw new IllegalStateException("Chiave privata RSA mancante: configura jwt.private-key");
		}
		if (publicKeyResource == null || !publicKeyResource.exists()) {
			throw new IllegalStateException("Chiave pubblica RSA mancante: configura jwt.public-key");
		}

		RSAPrivateKey privateKey = parsePrivateKey(privateKeyResource);
		RSAPublicKey publicKey = parsePublicKey(publicKeyResource);
		return new KeyPair(publicKey, privateKey);
	}

	@Bean
	public RSAPrivateKey rsaPrivateKey(KeyPair rsaKeyPair) {
		return (RSAPrivateKey) rsaKeyPair.getPrivate();
	}

	@Bean
	public RSAPublicKey rsaPublicKey(KeyPair rsaKeyPair) {
		return (RSAPublicKey) rsaKeyPair.getPublic();
	}

	@Bean
	public JwtEncoder jwtEncoder(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
		RSAKey rsaKey = new RSAKey.Builder(publicKey)
				.privateKey(privateKey)
				.algorithm(JWSAlgorithm.RS256)
				.build();

		return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsaKey)));
	}

	@Bean
	@Primary
	public JwtDecoder jwtDecoder(RSAPublicKey publicKey) {
		return buildDecoder(publicKey, "access");
	}

	@Bean
	public JwtDecoder refreshJwtDecoder(RSAPublicKey publicKey) {
		return buildDecoder(publicKey, "refresh");
	}

	private JwtDecoder buildDecoder(RSAPublicKey publicKey, String expectedType) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder
				.withPublicKey(publicKey)
				.build();

		OAuth2TokenValidator<Jwt> typeValidator =
				new JwtClaimValidator<>("type", expectedType::equals);

		decoder.setJwtValidator(
				new DelegatingOAuth2TokenValidator<>(
						JwtValidators.createDefaultWithIssuer(issuer),
						typeValidator
				)
		);

		return decoder;
	}

	private RSAPrivateKey parsePrivateKey(Resource resource) throws Exception {
		String pem = resource.getContentAsString(StandardCharsets.UTF_8)
				.replace("-----BEGIN PRIVATE KEY-----", "")
				.replace("-----END PRIVATE KEY-----", "")
				.replaceAll("\\s", "");

		byte[] decoded = Base64.getDecoder().decode(pem);
		PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(decoded);
		return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(keySpec);
	}

	private RSAPublicKey parsePublicKey(Resource resource) throws Exception {
		String pem = resource.getContentAsString(StandardCharsets.UTF_8)
				.replace("-----BEGIN PUBLIC KEY-----", "")
				.replace("-----END PUBLIC KEY-----", "")
				.replaceAll("\\s", "");

		byte[] decoded = Base64.getDecoder().decode(pem);
		X509EncodedKeySpec keySpec = new X509EncodedKeySpec(decoded);
		return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(keySpec);
	}
}