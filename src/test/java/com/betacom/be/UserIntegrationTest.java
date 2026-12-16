package com.betacom.be;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.ICategoryRepository;
import com.betacom.be.repositories.IGenreRepository;
import com.betacom.be.repositories.ILanguageRepository;
import com.betacom.be.repositories.IOrderRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.security.JwtService;

/** Integration test (MockMvc + H2) degli endpoint User: profilo personale e gestione admin. */
@SpringBootTest
@AutoConfigureMockMvc
class UserIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private IUserRepository userRepo;
	@Autowired private IRentalRepository rentalRepo;
	@Autowired private ICartItemRepository cartRepo;
	@Autowired private IOrderRepository orderRepo;
	@Autowired private IBookRepository bookRepo;
	@Autowired private IAuthorRepository authorRepo;
	@Autowired private IGenreRepository genreRepo;
	@Autowired private ICategoryRepository categoryRepo;
	@Autowired private ILanguageRepository languageRepo;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private JwtService jwtService;

	@BeforeEach
	void setUp() {
		rentalRepo.deleteAll();
		cartRepo.deleteAll();
		orderRepo.deleteAll();
		bookRepo.deleteAll();
		authorRepo.deleteAll();
		genreRepo.deleteAll();
		categoryRepo.deleteAll();
		languageRepo.deleteAll();
		userRepo.deleteAll();
	}

	private User saveUser(String username, UserRole role) {
		User u = new User();
		u.setUsername(username);
		u.setEmail(username + "@example.com");
		u.setPasswordHash(passwordEncoder.encode("Password1!"));
		u.setFirstName("Nome");
		u.setLastName("Cognome");
		u.setRole(role);
		u.setStatus(UserStatus.ACTIVE);
		u.setCreatedAt(Instant.now());
		return userRepo.save(u);
	}

	/* ---------- profilo personale ---------- */

	@Test
	void getAndUpdateOwnProfile() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		String token = jwtService.generateAccessToken(mario);

		mockMvc.perform(get("/api/users/me")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("mario"));

		mockMvc.perform(put("/api/users/me")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"firstName\":\"Giovanni\",\"lastName\":\"Verdi\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("Giovanni"))
				.andExpect(jsonPath("$.lastName").value("Verdi"));
	}

	@Test
	void changePassword_okThenWrongCurrent() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		String token = jwtService.generateAccessToken(mario);

		mockMvc.perform(patch("/api/users/me/password")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"Password1!\",\"newPassword\":\"NuovaPass1!\"}"))
				.andExpect(status().isNoContent());

		// la vecchia password ora non è più valida
		mockMvc.perform(patch("/api/users/me/password")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"Password1!\",\"newPassword\":\"AltraPass1!\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("user_password_wrong"));
	}

	@Test
	void anonymousCannotAccessProfile() throws Exception {
		mockMvc.perform(get("/api/users/me"))
				.andExpect(status().isUnauthorized());
	}

	/* ---------- admin ---------- */

	@Test
	void adminListsAndReadsUsers() throws Exception {
		saveUser("mario", UserRole.USER);
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		mockMvc.perform(get("/api/admin/users")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void adminChangesStatusAndRoleOfAnotherUser() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		mockMvc.perform(patch("/api/admin/users/" + mario.getId() + "/status")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"DISABLED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DISABLED"));

		mockMvc.perform(patch("/api/admin/users/" + mario.getId() + "/role")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"role\":\"AUTHOR\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("AUTHOR"));
	}

	@Test
	void adminCannotChangeOwnStatusOrRole() throws Exception {
		User admin = saveUser("admin", UserRole.ADMIN);
		String token = jwtService.generateAccessToken(admin);

		mockMvc.perform(patch("/api/admin/users/" + admin.getId() + "/status")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"DISABLED\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("user_self_status_change_not_allowed"));

		mockMvc.perform(patch("/api/admin/users/" + admin.getId() + "/role")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"role\":\"USER\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("user_self_role_change_not_allowed"));
	}

	@Test
	void userCannotAccessAdminUsers_forbidden() throws Exception {
		String user = jwtService.generateAccessToken(saveUser("mario", UserRole.USER));

		mockMvc.perform(get("/api/admin/users")
						.header("Authorization", "Bearer " + user))
				.andExpect(status().isForbidden());
	}
}
