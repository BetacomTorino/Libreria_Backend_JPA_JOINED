package com.betacom.be;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import com.betacom.be.models.Author;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IAuthorRequestRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.ICategoryRepository;
import com.betacom.be.repositories.ILanguageRepository;
import com.betacom.be.repositories.IOrderRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IUserRepository;

import tools.jackson.databind.ObjectMapper;

/**
 * Integration test (MockMvc + H2) degli endpoint Author.
 * Login reale per ottenere i token JWT (chiavi RSA effimere nei test).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthorIntegrationTest {

	private static final String PWD = "Password1!";

	@Autowired private MockMvc mockMvc;
	@Autowired private IUserRepository userRepository;
	@Autowired private IAuthorRepository authorRepository;
	@Autowired private IAuthorRequestRepository requestRepository;
	@Autowired private IOrderRepository orderRepository;
	@Autowired private IRentalRepository rentalRepository;
	@Autowired private ICartItemRepository cartRepository;
	@Autowired private IBookRepository bookRepository;
	@Autowired private ICategoryRepository categoryRepository;
	@Autowired private ILanguageRepository languageRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private ObjectMapper objectMapper;

	// pulizia FK-safe: svuota le tabelle che referenziano gli utenti prima di cancellarli
	// (il DB H2 dei test è condiviso tra le classi: Order/Cart lasciano dati committati)
	@BeforeEach
	void setUp() {
		requestRepository.deleteAll();
		rentalRepository.deleteAll();
		cartRepository.deleteAll();
		orderRepository.deleteAll();
		bookRepository.deleteAll();
		authorRepository.deleteAll();
		categoryRepository.deleteAll();
		languageRepository.deleteAll();
		userRepository.deleteAll();
	}

	/* ---------- helper ---------- */

	private User createUser(String username, UserRole role) {
		User u = new User();
		u.setUsername(username);
		u.setEmail(username + "@example.com");
		u.setPasswordHash(passwordEncoder.encode(PWD));
		u.setFirstName("Nome");
		u.setLastName("Cognome");
		u.setRole(role);
		u.setStatus(UserStatus.ACTIVE);
		u.setCreatedAt(Instant.now());
		return userRepository.save(u);
	}

	private String tokenFor(String username) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"" + username + "\",\"password\":\"" + PWD + "\"}"))
				.andExpect(status().isOk())
				.andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asString();
	}

	private Author saveAuthor(String firstName, String lastName) {
		Author a = new Author();
		a.setFirstName(firstName);
		a.setLastName(lastName);
		return authorRepository.save(a);
	}

	/* ---------- pubblico ---------- */

	@Test
	void listAndDetail_arePublic_andOrderedByLastName() throws Exception {
		saveAuthor("Mario", "Rossi");
		Author bianchi = saveAuthor("Luca", "Bianchi");

		mockMvc.perform(get("/api/authors"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].lastName").value("Bianchi")); // ordine alfabetico

		mockMvc.perform(get("/api/authors/" + bianchi.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("Luca"))
				.andExpect(jsonPath("$.hasAccount").value(false));
	}

	@Test
	void getById_notFound_returns404() throws Exception {
		mockMvc.perform(get("/api/authors/999999"))
				.andExpect(status().isNotFound());
	}

	@Test
	void search_byLastName() throws Exception {
		saveAuthor("Mario", "Rossi");
		saveAuthor("Luca", "Bianchi");

		mockMvc.perform(get("/api/authors/search").param("q", "ross"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].lastName").value("Rossi"));
	}

	/* ---------- admin ---------- */

	@Test
	void adminCanCreateUpdateDelete() throws Exception {
		createUser("admin", UserRole.ADMIN);
		String admin = tokenFor("admin");

		MvcResult created = mockMvc.perform(post("/api/admin/authors")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"firstName\":\"Nuovo\",\"lastName\":\"Autore\",\"biography\":\"bio\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.firstName").value("Nuovo"))
				.andReturn();

		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(put("/api/admin/authors")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":" + id + ",\"firstName\":\"Modificato\",\"lastName\":\"Autore\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("Modificato"));

		mockMvc.perform(delete("/api/admin/authors/" + id)
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isNoContent());
	}

	@Test
	void userCannotCreateAuthor_forbidden() throws Exception {
		createUser("mario", UserRole.USER);
		String user = tokenFor("mario");

		mockMvc.perform(post("/api/admin/authors")
						.header("Authorization", "Bearer " + user)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"firstName\":\"X\",\"lastName\":\"Y\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void create_withBlankName_returns400() throws Exception {
		createUser("admin", UserRole.ADMIN);
		String admin = tokenFor("admin");

		mockMvc.perform(post("/api/admin/authors")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"firstName\":\"\",\"lastName\":\"Autore\"}"))
				.andExpect(status().isBadRequest());
	}
}
