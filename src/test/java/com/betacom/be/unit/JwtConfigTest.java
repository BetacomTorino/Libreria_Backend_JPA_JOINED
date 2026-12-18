package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.betacom.be.configurations.JwtConfig;

/** Unit test di JwtConfig: chiavi effimere, chiavi mancanti e parsing da PEM. */
class JwtConfigTest {

	private JwtConfig config(boolean ephemeral, Resource priv, Resource pub) {
		JwtConfig c = new JwtConfig();
		ReflectionTestUtils.setField(c, "generateEphemeralKeys", ephemeral);
		ReflectionTestUtils.setField(c, "privateKeyResource", priv);
		ReflectionTestUtils.setField(c, "publicKeyResource", pub);
		ReflectionTestUtils.setField(c, "issuer", "libreria-backend");
		return c;
	}

	private KeyPair generate() throws Exception {
		KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
		g.initialize(2048);
		return g.generateKeyPair();
	}

	private Resource pem(String header, byte[] der) {
		String body = Base64.getEncoder().encodeToString(der);
		String content = "-----BEGIN " + header + "-----\n" + body + "\n-----END " + header + "-----\n";
		return new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void ephemeralKeys_buildAllBeans() throws Exception {
		JwtConfig c = config(true, null, null);

		KeyPair kp = c.rsaKeyPair();
		assertNotNull(kp);

		RSAPrivateKey priv = c.rsaPrivateKey(kp);
		RSAPublicKey pub = c.rsaPublicKey(kp);
		assertNotNull(priv);
		assertNotNull(pub);

		JwtEncoder enc = c.jwtEncoder(pub, priv);
		JwtDecoder access = c.jwtDecoder(pub);
		JwtDecoder refresh = c.refreshJwtDecoder(pub);
		assertNotNull(enc);
		assertNotNull(access);
		assertNotNull(refresh);
	}

	@Test
	void missingPrivateKey_throws() {
		JwtConfig c = config(false, null, null);
		assertThrows(IllegalStateException.class, c::rsaKeyPair);
	}

	@Test
	void missingPublicKey_throws() throws Exception {
		Resource priv = pem("PRIVATE KEY", generate().getPrivate().getEncoded());
		JwtConfig c = config(false, priv, null);
		assertThrows(IllegalStateException.class, c::rsaKeyPair);
	}

	@Test
	void parsesKeysFromPem() throws Exception {
		KeyPair src = generate();
		Resource priv = pem("PRIVATE KEY", src.getPrivate().getEncoded()); // PKCS#8
		Resource pub = pem("PUBLIC KEY", src.getPublic().getEncoded());    // X.509

		JwtConfig c = config(false, priv, pub);
		KeyPair kp = c.rsaKeyPair();

		assertNotNull(kp.getPrivate());
		assertNotNull(kp.getPublic());
		assertNotNull(c.jwtEncoder((RSAPublicKey) kp.getPublic(), (RSAPrivateKey) kp.getPrivate()));
	}
}
