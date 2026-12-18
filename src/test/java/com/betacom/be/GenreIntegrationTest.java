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
import com.betacom.be.models.Book;
import com.betacom.be.models.Category;
import com.betacom.be.models.Genre;
import com.betacom.be.models.Language;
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

import tools.jackson.databind.ObjectMapper;

/** Integration test (MockMvc + H2) degli endpoint Genre: lettura pubblica e CRUD admin. */
@SpringBootTest
@AutoConfigureMockMvc
class GenreIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private IGenreRepository genreRepo;
	@Autowired private IUserRepository userRepo;
	@Autowired private IRentalRepository rentalRepo;
	@Autowired private ICartItemRepository cartRepo;
	@Autowired private IOrderRepository orderRepo;
	@Autowired private IBookRepository bookRepo;
	@Autowired private IAuthorRepository authorRepo;
	@Autowired private ICategoryRepository categoryRepo;
	@Autowired private ILanguageRepository languageRepo;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private JwtService jwtService;
	@Autowired private ObjectMapper objectMapper;

	// pulizia FK-safe (il DB H2 dei test è condiviso tra le classi)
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

	private Genre saveGenre(String name) {
		Genre g = new Genre();
		g.setName(name);
		return genreRepo.save(g);
	}

	/* ---------- pubblico ---------- */

	@Test
	void listAndDetail_arePublic() throws Exception {
		saveGenre("Fantasy");
		Genre giallo = saveGenre("Giallo");

		mockMvc.perform(get("/api/genres"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));

		mockMvc.perform(get("/api/genres/" + giallo.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Giallo"));
	}

	@Test
	void getById_notFound_returns404() throws Exception {
		mockMvc.perform(get("/api/genres/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("genre_not_found"));
	}

	/* ---------- admin ---------- */

	@Test
	void adminCanCreateUpdateDelete() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		MvcResult created = mockMvc.perform(post("/api/admin/genres")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Distopico\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Distopico"))
				.andReturn();

		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(put("/api/admin/genres")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":" + id + ",\"name\":\"Distopia\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Distopia"));

		mockMvc.perform(delete("/api/admin/genres/" + id)
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isNoContent());
	}

	@Test
	void duplicateName_returns409() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));
		saveGenre("Fantasy");

		mockMvc.perform(post("/api/admin/genres")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Fantasy\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("genre_already_exists"));
	}

	@Test
	void userCannotCreateGenre_forbidden() throws Exception {
		String user = jwtService.generateAccessToken(saveUser("mario", UserRole.USER));

		mockMvc.perform(post("/api/admin/genres")
						.header("Authorization", "Bearer " + user)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Horror\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void create_withBlankName_returns400() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		mockMvc.perform(post("/api/admin/genres")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest());
	}

	/* ---------- scenari piu' pesanti ---------- */

	/** Ciclo completo admin (create/update/delete) verificato attraverso gli endpoint PUBBLICI. */
	@Test
	void fullLifecycle_reflectedInPublicEndpoints() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		MvcResult created = mockMvc.perform(post("/api/admin/genres")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Thriller\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		// subito visibile al pubblico
		mockMvc.perform(get("/api/genres"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].name").value("Thriller"));

		// update -> il dettaglio pubblico riflette il nuovo nome
		mockMvc.perform(put("/api/admin/genres")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":" + id + ",\"name\":\"Thriller psicologico\"}"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/genres/" + id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Thriller psicologico"));

		// delete -> sparisce dal dettaglio e dalla lista
		mockMvc.perform(delete("/api/admin/genres/" + id)
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/genres/" + id))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("genre_not_found"));
		mockMvc.perform(get("/api/genres"))
				.andExpect(jsonPath("$.length()").value(0));
	}

	/** Non si puo' eliminare un genere ancora collegato a un libro (book_genres, RESTRICT lato business). */
	@Test
	void delete_genreInUseByBook_returns409() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));
		Genre g = saveGenre("Avventura");
		saveBookWithGenre(g);

		mockMvc.perform(delete("/api/admin/genres/" + g.getId())
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("genre_in_use"));
	}

	/** L'unicita' del nome e' case-insensitive anche in update (un altro genere con lo stesso nome). */
	@Test
	void update_toExistingName_caseInsensitive_returns409() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));
		saveGenre("Fantasy");
		Genre giallo = saveGenre("Giallo");

		mockMvc.perform(put("/api/admin/genres")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":" + giallo.getId() + ",\"name\":\"fantasy\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("genre_already_exists"));
	}

	@Test
	void update_nonExistentGenre_returns404() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));
		mockMvc.perform(put("/api/admin/genres")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":999999,\"name\":\"Qualcosa\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("genre_not_found"));
	}

	/** Crea un libro fisico APPROVED collegato al genere (serve per la regola "genere in uso"). */
	private Book saveBookWithGenre(Genre genre) {
		Language lang = new Language();
		lang.setLang("Italiano");
		lang = languageRepo.save(lang);

		Category cat = new Category();
		cat.setName("Narrativa");
		cat = categoryRepo.save(cat);

		Book b = new Book();
		b.setIsbn("9788800000900");
		b.setTitle("Libro con genere");
		b.setDescription("descrizione");
		b.setFormat(BookFormat.PHYSICAL);
		b.setLanguage(lang);
		b.setCategory(cat);
		b.setPublisher("Editore Test");
		b.setPublicationDate(LocalDate.of(2024, 1, 1));
		b.setPurchasePrice(new BigDecimal("20.00"));
		b.setRentalPrice(new BigDecimal("5.00"));
		b.setStatus(BooksStatus.APPROVED);
		b.setCreatedAt(Instant.now());
		b.setPageCount(100);
		b.setAvailableCopies(1);
		b.getGenres().add(genre);
		return bookRepo.save(b);
	}
}
