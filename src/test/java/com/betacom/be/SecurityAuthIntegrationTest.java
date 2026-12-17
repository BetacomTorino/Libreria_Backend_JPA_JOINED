package com.betacom.be;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IUserRepository;

import jakarta.servlet.http.Cookie;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAuthIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private IUserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void setUp() {
		userRepository.deleteAll();
	}

	@Test
	void registerLoginMeRefreshAndRoleAccessFlow() throws Exception {
		String registerBody = """
				{
				  "username": "mario",
				  "email": "mario@example.com",
				  "password": "Password1!",
				  "firstName": "Mario",
				  "lastName": "Rossi",
				  "phone": "+39 3331234567",
				  "street": "Via Roma 1",
				  "city": "Torino",
				  "zipCode": "10100",
				  "province": "TO"
				}
				""";

		// 1. Register forces role=USER and status=ACTIVE
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registerBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.username").value("mario"))
				.andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.status").value("ACTIVE"));

		// 2. Login returns accessToken + HttpOnly refresh_token cookie
		String loginBody = """
				{
				  "username": "mario",
				  "password": "Password1!"
				}
				""";

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(cookie().exists("refresh_token"))
				.andExpect(cookie().httpOnly("refresh_token", true))
				.andReturn();

		JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
		String accessToken = loginJson.get("accessToken").asString();
		Cookie refreshCookie = loginResult.getResponse().getCookie("refresh_token");
		assertThat(refreshCookie).isNotNull();

		// 3. /api/auth/me requires valid access token
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("mario"));

		// 4. Refresh token cannot be used as Bearer access token
		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + refreshCookie.getValue()))
				.andExpect(status().isUnauthorized());

		// 5. /api/auth/refresh issues a new access token from the cookie
		mockMvc.perform(post("/api/auth/refresh")
						.cookie(refreshCookie))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty());

		// 6. USER cannot access /api/admin/** (403 Forbidden), can access /api/orders (200 OK)
		mockMvc.perform(get("/api/admin/orders")
						.header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk());
	}

	@Test
	void disabledUserCanLoginWithRestrictedAccessDeletedUserCannotLoginAndAdminCanAccessAdminEndpoints() throws Exception {
		User disabled = new User();
		disabled.setUsername("bloccato");
		disabled.setEmail("bloccato@example.com");
		disabled.setPasswordHash(passwordEncoder.encode("Password1!"));
		disabled.setFirstName("Luca");
		disabled.setLastName("Bianchi");
		disabled.setRole(UserRole.USER);
		disabled.setStatus(UserStatus.DISABLED);
		disabled.setCreatedAt(Instant.now());
		userRepository.save(disabled);

		// DISABLED user can still login and inspect /api/auth/me, but cannot use logged-in features
		MvcResult disabledLogin = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"bloccato\",\"password\":\"Password1!\"}"))
				.andExpect(status().isOk())
				.andReturn();

		String disabledToken = objectMapper.readTree(disabledLogin.getResponse().getContentAsString())
				.get("accessToken").asString();

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + disabledToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DISABLED"));

		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + disabledToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/cart")
						.header("Authorization", "Bearer " + disabledToken))
				.andExpect(status().isForbidden());

		// DELETED user cannot login at all
		User deleted = new User();
		deleted.setUsername("eliminato");
		deleted.setEmail("eliminato@example.com");
		deleted.setPasswordHash(passwordEncoder.encode("Password1!"));
		deleted.setFirstName("Paolo");
		deleted.setLastName("Verdi");
		deleted.setRole(UserRole.USER);
		deleted.setStatus(UserStatus.DELETED);
		deleted.setCreatedAt(Instant.now());
		userRepository.save(deleted);

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"eliminato\",\"password\":\"Password1!\"}"))
				.andExpect(status().isForbidden());

		User admin = new User();
		admin.setUsername("admin");
		admin.setEmail("admin@example.com");
		admin.setPasswordHash(passwordEncoder.encode("AdminPass1!"));
		admin.setFirstName("Admin");
		admin.setLastName("User");
		admin.setRole(UserRole.ADMIN);
		admin.setStatus(UserStatus.ACTIVE);
		admin.setCreatedAt(Instant.now());
		userRepository.save(admin);

		MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin\",\"password\":\"AdminPass1!\"}"))
				.andExpect(status().isOk())
				.andReturn();

		String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
				.get("accessToken").asString();

		mockMvc.perform(get("/api/admin/orders")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());
	}
}