package com.betacom.be;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import com.betacom.be.models.Address;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IUserRepository;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class UserIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private IUserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	private User mario;
	private User luigi;
	private User admin;

	@BeforeEach
	void setUp() {
		userRepository.deleteAll();
		mario = saveUser("mario", "mario@example.com", "Password1!", UserRole.USER, UserStatus.ACTIVE);
		luigi = saveUser("luigi", "luigi@example.com", "Password1!", UserRole.USER, UserStatus.ACTIVE);
		admin = saveUser("admin", "admin@example.com", "AdminPass1!", UserRole.ADMIN, UserStatus.ACTIVE);
	}

	@Test
	void userProfileUpdatePasswordChangeAndSelfDeactivationFlow() throws Exception {
		String marioToken = loginAndGetAccessToken("mario", "Password1!");

		// 1. GET /api/users/me
		mockMvc.perform(get("/api/users/me")
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("mario"))
				.andExpect(jsonPath("$.province").value("TO"));

		// 2. PUT /api/users/me - aggiornamento profilo e normalizzazione provincia
		String updateBody = """
				{
				  "firstName": "Marietto",
				  "city": "Milano",
				  "zipCode": "20100",
				  "province": "mi"
				}
				""";

		mockMvc.perform(put("/api/users/me")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(updateBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("Marietto"))
				.andExpect(jsonPath("$.city").value("Milano"))
				.andExpect(jsonPath("$.zipCode").value("20100"))
				.andExpect(jsonPath("$.province").value("MI"));

		// 3. PUT /api/users/me - conflitto username/email gia' usati da un altro utente
		mockMvc.perform(put("/api/users/me")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"luigi\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("user_username_exists"));

		mockMvc.perform(put("/api/users/me")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"luigi@example.com\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("user_email_exists"));

		// 4. PATCH /api/users/me/password - password attuale sbagliata -> 400
		mockMvc.perform(patch("/api/users/me/password")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"Sbagliata1!\",\"newPassword\":\"NuovaPass1!\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("user_password_wrong"));

		// 5. PATCH /api/users/me/password - nuova password uguale alla vecchia -> 400
		mockMvc.perform(patch("/api/users/me/password")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"Password1!\",\"newPassword\":\"Password1!\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("user_password_same"));

		// 6. PATCH /api/users/me/password - cambio riuscito -> 204 e login con nuova password
		mockMvc.perform(patch("/api/users/me/password")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"Password1!\",\"newPassword\":\"NuovaPass1!\"}"))
				.andExpect(status().isNoContent());

		String refreshedToken = loginAndGetAccessToken("mario", "NuovaPass1!");
		assertThat(refreshedToken).isNotBlank();

		// 7. DELETE /api/users/me - soft delete -> status DELETED, login bloccato (403)
		mockMvc.perform(delete("/api/users/me")
						.header("Authorization", "Bearer " + refreshedToken))
				.andExpect(status().isNoContent());

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"mario\",\"password\":\"NuovaPass1!\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminUserManagementAndGuardsFlow() throws Exception {
		String userToken = loginAndGetAccessToken("mario", "Password1!");
		String adminToken = loginAndGetAccessToken("admin", "AdminPass1!");

		// 1. Un utente normale non puo' accedere a /api/admin/users
		mockMvc.perform(get("/api/admin/users")
						.header("Authorization", "Bearer " + userToken))
				.andExpect(status().isForbidden());

		// 2. Admin lista tutti gli utenti e filtra per role e status
		mockMvc.perform(get("/api/admin/users")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3));

		mockMvc.perform(get("/api/admin/users")
						.param("role", "ADMIN")
						.param("status", "ACTIVE")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].username").value("admin"));

		// 3. Admin legge dettaglio utente esistente e riceve 404 per inesistente
		mockMvc.perform(get("/api/admin/users/{id}", luigi.getId())
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("luigi"));

		mockMvc.perform(get("/api/admin/users/{id}", 999999L)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("user_not_found"));

		// 4. Admin disabilita luigi: puo' accedere e leggere /users/me ma e' bloccato (403) sulle altre funzioni
		mockMvc.perform(patch("/api/admin/users/{id}/status", luigi.getId())
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"DISABLED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DISABLED"));

		String disabledLuigiToken = loginAndGetAccessToken("luigi", "Password1!");

		mockMvc.perform(get("/api/users/me")
						.header("Authorization", "Bearer " + disabledLuigiToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DISABLED"));

		mockMvc.perform(put("/api/users/me")
						.header("Authorization", "Bearer " + disabledLuigiToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"firstName\":\"Bloccato\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + disabledLuigiToken))
				.andExpect(status().isForbidden());

		// Admin riattiva luigi: torna a usare le funzioni da utente loggato
		mockMvc.perform(patch("/api/admin/users/{id}/status", luigi.getId())
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"ACTIVE\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACTIVE"));

		String reactivatedLuigiToken = loginAndGetAccessToken("luigi", "Password1!");
		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + reactivatedLuigiToken))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/admin/users/{id}/role", mario.getId())
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"role\":\"AUTHOR\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("AUTHOR"));

		// 5. Un utente DELETED non puo' piu' essere riattivato o modificato dall'admin
		mockMvc.perform(patch("/api/admin/users/{id}/status", luigi.getId())
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"DELETED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DELETED"));

		mockMvc.perform(patch("/api/admin/users/{id}/status", luigi.getId())
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"ACTIVE\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("user_already_deleted"));

		mockMvc.perform(patch("/api/admin/users/{id}/role", luigi.getId())
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"role\":\"AUTHOR\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("user_already_deleted"));

		// 6. Admin non puo' modificare stato o ruolo del proprio stesso account
		mockMvc.perform(patch("/api/admin/users/{id}/status", admin.getId())
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"DISABLED\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("user_self_status_change_not_allowed"));

		mockMvc.perform(patch("/api/admin/users/{id}/role", admin.getId())
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"role\":\"USER\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("user_self_role_change_not_allowed"));
	}

	private User saveUser(String username, String email, String rawPassword, UserRole role, UserStatus status) {
		User u = new User();
		u.setUsername(username);
		u.setEmail(email);
		u.setPasswordHash(passwordEncoder.encode(rawPassword));
		u.setFirstName("Nome");
		u.setLastName("Cognome");
		u.setPhone("+39 3331234567");
		u.setAddress(new Address("Via Roma 1", "Torino", "10100", "TO"));
		u.setRole(role);
		u.setStatus(status);
		u.setCreatedAt(Instant.now());
		return userRepository.save(u);
	}

	private String loginAndGetAccessToken(String username, String password) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
				.andExpect(status().isOk())
				.andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asString();
	}
}