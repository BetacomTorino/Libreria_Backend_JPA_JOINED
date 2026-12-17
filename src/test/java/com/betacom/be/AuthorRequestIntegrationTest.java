package com.betacom.be;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * Integration test (MockMvc + H2) degli endpoint AuthorRequest:
 * invio utente, regola "una PENDING per utente", approvazione (promozione ad AUTHOR + scheda),
 * rifiuto con motivo obbligatorio, e protezione admin.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthorRequestIntegrationTest {

	private static final String PWD = "Password1!";

	@Autowired private MockMvc mockMvc;
	@Autowired private IUserRepository userRepository;
	@Autowired private IAuthorRequestRepository requestRepository;
	@Autowired private IAuthorRepository authorRepository;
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
		u.setFirstName("Mario");
		u.setLastName("Rossi");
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

	private long createRequest(String bearer) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/author-requests")
						.header("Authorization", "Bearer " + bearer)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"biography\":\"Scrivo romanzi dal 2010.\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
	}

	/* ---------- utente ---------- */

	@Test
	void userCreatesAndListsOwnRequests() throws Exception {
		createUser("mario", UserRole.USER);
		String user = tokenFor("mario");

		createRequest(user);

		mockMvc.perform(get("/api/author-requests")
						.header("Authorization", "Bearer " + user))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].status").value("PENDING"));
	}

	@Test
	void onlyOnePendingRequestPerUser_conflict() throws Exception {
		createUser("mario", UserRole.USER);
		String user = tokenFor("mario");

		createRequest(user);

		mockMvc.perform(post("/api/author-requests")
						.header("Authorization", "Bearer " + user)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"biography\":\"Seconda richiesta.\"}"))
				.andExpect(status().isConflict());
	}

	@Test
	void anonymousCannotCreateRequest() throws Exception {
		mockMvc.perform(post("/api/author-requests")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"biography\":\"x\"}"))
				.andExpect(status().isUnauthorized());
	}

	/* ---------- admin ---------- */

	@Test
	void adminApprove_promotesUserToAuthor_andCreatesProfile() throws Exception {
		User mario = createUser("mario", UserRole.USER);
		String user = tokenFor("mario");
		long reqId = createRequest(user);

		createUser("admin", UserRole.ADMIN);
		String admin = tokenFor("admin");

		mockMvc.perform(patch("/api/admin/author-requests/" + reqId + "/decision")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"APPROVED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("APPROVED"));

		// l'utente è diventato AUTHOR ed esiste una scheda collegata
		assertThat(userRepository.findById(mario.getId()).orElseThrow().getRole()).isEqualTo(UserRole.AUTHOR);
		assertThat(authorRepository.findByUserId(mario.getId())).isPresent();
	}

	@Test
	void adminReject_requiresReason() throws Exception {
		createUser("mario", UserRole.USER);
		String user = tokenFor("mario");
		long reqId = createRequest(user);

		createUser("admin", UserRole.ADMIN);
		String admin = tokenFor("admin");

		// rifiuto senza motivo -> 400 (validazione AuthorRequest_decision_Invalid)
		mockMvc.perform(patch("/api/admin/author-requests/" + reqId + "/decision")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"REJECTED\"}"))
				.andExpect(status().isBadRequest());

		// rifiuto con motivo -> 200
		mockMvc.perform(patch("/api/admin/author-requests/" + reqId + "/decision")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"REJECTED\",\"rejectionReason\":\"Dati non sufficienti\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("REJECTED"))
				.andExpect(jsonPath("$.rejectionReason").value("Dati non sufficienti"));
	}

	@Test
	void userCannotAccessAdminList_forbidden() throws Exception {
		createUser("mario", UserRole.USER);
		String user = tokenFor("mario");

		mockMvc.perform(get("/api/admin/author-requests")
						.header("Authorization", "Bearer " + user))
				.andExpect(status().isForbidden());
	}
}
