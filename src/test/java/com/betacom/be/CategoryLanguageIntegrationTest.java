package com.betacom.be;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.models.Address;
import com.betacom.be.models.Book;
import com.betacom.be.models.Category;
import com.betacom.be.models.Language;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.ICategoryRepository;
import com.betacom.be.repositories.ILanguageRepository;
import com.betacom.be.repositories.IOrderRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.security.JwtService;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class CategoryLanguageIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private IUserRepository userRepo;

	@Autowired
	private ICategoryRepository categoryRepo;

	@Autowired
	private ILanguageRepository languageRepo;

	@Autowired
	private IBookRepository bookRepo;

	@Autowired
	private ICartItemRepository cartRepo;

	@Autowired
	private IOrderRepository orderRepo;

	@Autowired
	private IRentalRepository rentalRepo;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ObjectMapper objectMapper;

	private String adminToken;
	private String userToken;

	@BeforeEach
	void setUp() {
		rentalRepo.deleteAll();
		cartRepo.deleteAll();
		orderRepo.deleteAll();
		bookRepo.deleteAll();
		categoryRepo.deleteAll();
		languageRepo.deleteAll();
		userRepo.deleteAll();

		User admin = saveUser("admin_cat", "admin_cat@example.com", UserRole.ADMIN);
		User user = saveUser("user_cat", "user_cat@example.com", UserRole.USER);
		adminToken = jwtService.generateAccessToken(admin);
		userToken = jwtService.generateAccessToken(user);
	}

	/* ===================== CATEGORY ===================== */

	@Test
	void categoryCrudValidationDuplicatesAndInUseGuard() throws Exception {
		// Sicurezza endpoint admin
		mockMvc.perform(post("/api/admin/categories")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Narrativa\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("unauthorized"));

		mockMvc.perform(post("/api/admin/categories")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Narrativa\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("access_denied"));

		// Validazione input blank
		mockMvc.perform(post("/api/admin/categories")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"   \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("validation_failed"));

		// Creazione (con trim)
		MvcResult created1 = mockMvc.perform(post("/api/admin/categories")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"  Saggistica  \"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.name").value("Saggistica"))
				.andReturn();
		Long saggisticaId = objectMapper.readTree(created1.getResponse().getContentAsString()).get("id").asLong();

		MvcResult created2 = mockMvc.perform(post("/api/admin/categories")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Fumetti\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Fumetti"))
				.andReturn();
		Long fumettiId = objectMapper.readTree(created2.getResponse().getContentAsString()).get("id").asLong();

		// Duplicato case-insensitive in create
		mockMvc.perform(post("/api/admin/categories")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"saggistica\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("category_already_exists"));

		// Lista pubblica ordinata alfabeticamente
		mockMvc.perform(get("/api/categories"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Fumetti"))
				.andExpect(jsonPath("$[1].name").value("Saggistica"));

		// Dettaglio pubblico e 404
		mockMvc.perform(get("/api/categories/{id}", saggisticaId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Saggistica"));

		mockMvc.perform(get("/api/categories/{id}", 999999L))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("category_not_found"));

		// Update: id obbligatorio
		mockMvc.perform(put("/api/admin/categories")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Narrativa\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("validation_failed"));

		// Update: conflitto con altra categoria
		mockMvc.perform(put("/api/admin/categories")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":%d,\"name\":\"FUMETTI\"}".formatted(saggisticaId)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("category_already_exists"));

		// Update valido
		mockMvc.perform(put("/api/admin/categories")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":%d,\"name\":\"Narrativa\"}".formatted(saggisticaId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Narrativa"));

		// Delete bloccata se usata da un libro
		Language lang = saveLanguage("Italiano");
		Category cat = categoryRepo.findById(saggisticaId).orElseThrow();
		savePhysicalBook("9788800009001", "Libro Test Categoria", cat, lang);

		mockMvc.perform(delete("/api/admin/categories/{id}", saggisticaId)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("category_in_use"));

		// Delete consentita su categoria non usata
		mockMvc.perform(delete("/api/admin/categories/{id}", fumettiId)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/categories/{id}", fumettiId))
				.andExpect(status().isNotFound());
	}

	/* ===================== LANGUAGE ===================== */

	@Test
	void languageCrudValidationDuplicatesAndInUseGuard() throws Exception {
		// Sicurezza endpoint admin
		mockMvc.perform(post("/api/admin/languages")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"lang\":\"Italiano\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("unauthorized"));

		mockMvc.perform(post("/api/admin/languages")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"lang\":\"Italiano\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("access_denied"));

		// Validazione pattern (numeri non ammessi)
		mockMvc.perform(post("/api/admin/languages")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"lang\":\"Italiano123\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("validation_failed"));

		// Creazione (con trim)
		MvcResult created1 = mockMvc.perform(post("/api/admin/languages")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"lang\":\"  Spagnolo  \"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.lang").value("Spagnolo"))
				.andReturn();
		Long spagnoloId = objectMapper.readTree(created1.getResponse().getContentAsString()).get("id").asLong();

		MvcResult created2 = mockMvc.perform(post("/api/admin/languages")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"lang\":\"Francese\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.lang").value("Francese"))
				.andReturn();
		Long franceseId = objectMapper.readTree(created2.getResponse().getContentAsString()).get("id").asLong();

		// Duplicato case-insensitive in create
		mockMvc.perform(post("/api/admin/languages")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"lang\":\"spagnolo\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("language_already_exists"));

		// Lista pubblica ordinata alfabeticamente
		mockMvc.perform(get("/api/languages"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].lang").value("Francese"))
				.andExpect(jsonPath("$[1].lang").value("Spagnolo"));

		// Dettaglio pubblico e 404
		mockMvc.perform(get("/api/languages/{id}", spagnoloId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.lang").value("Spagnolo"));

		mockMvc.perform(get("/api/languages/{id}", 999999L))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("language_not_found"));

		// Update: conflitto con altra lingua
		mockMvc.perform(put("/api/admin/languages")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":%d,\"lang\":\"FRANCESE\"}".formatted(spagnoloId)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("language_already_exists"));

		// Update valido
		mockMvc.perform(put("/api/admin/languages")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":%d,\"lang\":\"Italiano\"}".formatted(spagnoloId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.lang").value("Italiano"));

		// Delete bloccata se usata da un libro
		Category cat = saveCategory("Narrativa");
		Language lang = languageRepo.findById(spagnoloId).orElseThrow();
		savePhysicalBook("9788800009002", "Libro Test Lingua", cat, lang);

		mockMvc.perform(delete("/api/admin/languages/{id}", spagnoloId)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("language_in_use"));

		// Delete consentita su lingua non usata
		mockMvc.perform(delete("/api/admin/languages/{id}", franceseId)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/languages/{id}", franceseId))
				.andExpect(status().isNotFound());
	}

	/* ===================== HELPER ===================== */

	private User saveUser(String username, String email, UserRole role) {
		User u = new User();
		u.setUsername(username);
		u.setEmail(email);
		u.setPasswordHash(passwordEncoder.encode("Password1!"));
		u.setFirstName("Nome");
		u.setLastName("Cognome");
		u.setPhone("+39 3331234567");
		u.setAddress(new Address("Via Garibaldi 5", "Torino", "10100", "TO"));
		u.setRole(role);
		u.setStatus(UserStatus.ACTIVE);
		u.setCreatedAt(Instant.now());
		return userRepo.save(u);
	}

	private Category saveCategory(String name) {
		Category c = new Category();
		c.setName(name);
		return categoryRepo.save(c);
	}

	private Language saveLanguage(String lang) {
		Language l = new Language();
		l.setLang(lang);
		return languageRepo.save(l);
	}

	private Book savePhysicalBook(String isbn, String title, Category category, Language language) {
		Book b = new Book();
		b.setIsbn(isbn);
		b.setTitle(title);
		b.setDescription("Descrizione di " + title);
		b.setFormat(BookFormat.PHYSICAL);
		b.setLanguage(language);
		b.setCategory(category);
		b.setPublisher("Editore Test");
		b.setPublicationDate(LocalDate.of(2024, 1, 15));
		b.setPurchasePrice(new BigDecimal("15.00"));
		b.setRentalPrice(new BigDecimal("4.00"));
		b.setStatus(BooksStatus.APPROVED);
		b.setCreatedAt(Instant.now());
		b.setPageCount(200);
		b.setAvailableCopies(3);
		return bookRepo.save(b);
	}
}