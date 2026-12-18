package com.betacom.be;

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
import com.betacom.be.models.Author;
import com.betacom.be.models.Category;
import com.betacom.be.models.Genre;
import com.betacom.be.models.Language;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IAuthorRequestRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICartItemRepository;
import com.betacom.be.repositories.ICategoryRepository;
import com.betacom.be.repositories.IGenreRepository;
import com.betacom.be.repositories.ILanguageRepository;
import com.betacom.be.repositories.IOrderRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IReviewMessageRepository;
import com.betacom.be.repositories.IReviewRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.security.JwtService;

import tools.jackson.databind.ObjectMapper;

/** Integration test (MockMvc + H2) degli endpoint BookController (gestione libri autore/admin). */
@SpringBootTest
@AutoConfigureMockMvc
class BookIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private IUserRepository userRepo;
	@Autowired private IBookRepository bookRepo;
	@Autowired private IAuthorRepository authorRepo;
	@Autowired private IAuthorRequestRepository requestRepo;
	@Autowired private IGenreRepository genreRepo;
	@Autowired private ICategoryRepository categoryRepo;
	@Autowired private ILanguageRepository languageRepo;
	@Autowired private IReviewMessageRepository reviewMessageRepo;
	@Autowired private IReviewRepository reviewRepo;
	@Autowired private IRentalRepository rentalRepo;
	@Autowired private ICartItemRepository cartRepo;
	@Autowired private IOrderRepository orderRepo;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private JwtService jwtService;
	@Autowired private ObjectMapper objectMapper;

	private Language italian;
	private Category fiction;
	private Genre giallo;
	private Author authorCard;

	@BeforeEach
	void setUp() {
		// pulizia FK-safe (DB H2 condiviso tra le classi)
		reviewMessageRepo.deleteAll();
		reviewRepo.deleteAll();
		rentalRepo.deleteAll();
		cartRepo.deleteAll();
		orderRepo.deleteAll();
		requestRepo.deleteAll();
		bookRepo.deleteAll();
		authorRepo.deleteAll();
		genreRepo.deleteAll();
		categoryRepo.deleteAll();
		languageRepo.deleteAll();
		userRepo.deleteAll();

		italian = new Language();
		italian.setLang("Italiano");
		italian = languageRepo.save(italian);

		fiction = new Category();
		fiction.setName("Narrativa");
		fiction = categoryRepo.save(fiction);

		giallo = new Genre();
		giallo.setName("Giallo");
		giallo = genreRepo.save(giallo);

		authorCard = new Author();
		authorCard.setFirstName("Italo");
		authorCard.setLastName("Calvino");
		authorCard = authorRepo.save(authorCard);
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

	/** JSON di un libro fisico valido; authorIds/genreIds puntano ai dati del setUp. */
	private String bookJson(String isbn, String title, long authorId) {
		return """
				{
				  "isbn": "%s",
				  "title": "%s",
				  "description": "Una descrizione",
				  "format": "PHYSICAL",
				  "languageId": %d,
				  "publisher": "Editore Test",
				  "publicationDate": "2024-01-01",
				  "purchasePrice": 20.00,
				  "rentalPrice": 5.00,
				  "categoryId": %d,
				  "pageCount": 200,
				  "availableCopies": 3,
				  "authorIds": [%d],
				  "genreIds": [%d]
				}
				""".formatted(isbn, title, italian.getId(), fiction.getId(), authorId, giallo.getId());
	}

	/* ===================== ADMIN ===================== */

	@Test
	void adminCreate_isApproved_andAppearsInAdminList_andStockUpdatable() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		MvcResult created = mockMvc.perform(post("/api/admin/books")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content(bookJson("9788800000001", "Il barone rampante", authorCard.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("APPROVED"))
				.andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		// elenco di gestione
		mockMvc.perform(get("/api/admin/books").header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1));

		// coda di approvazione: vuota (il libro dell'admin nasce APPROVED)
		mockMvc.perform(get("/api/admin/books/pending").header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(0));

		// magazzino
		mockMvc.perform(patch("/api/admin/books/" + id + "/stock")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"copies\": 10}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.availableCopies").value(10));

		// ritiro dal catalogo
		mockMvc.perform(post("/api/admin/books/" + id + "/withdraw")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("WITHDRAWN"));
	}

	@Test
	void adminCreate_duplicateIsbn_returns409() throws Exception {
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));
		String body = bookJson("9788800000002", "Primo", authorCard.getId());
		mockMvc.perform(post("/api/admin/books").header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());

		mockMvc.perform(post("/api/admin/books").header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("book_isbn_exists"));
	}

	@Test
	void userCannotAccessAdminBooks_forbidden() throws Exception {
		String user = jwtService.generateAccessToken(saveUser("mario", UserRole.USER));
		mockMvc.perform(get("/api/admin/books").header("Authorization", "Bearer " + user))
				.andExpect(status().isForbidden());
	}

	/* ===================== AUTORE ===================== */

	@Test
	void authorFlow_createDraft_submit_thenAdminApprove() throws Exception {
		// utente AUTHOR collegato alla scheda autore
		User authorUser = saveUser("autore", UserRole.AUTHOR);
		authorCard.setUser(authorUser);
		authorRepo.save(authorCard);
		String author = jwtService.generateAccessToken(authorUser);

		// create -> DRAFT (authorIds vuoto: il service aggiunge la scheda propria)
		MvcResult created = mockMvc.perform(post("/api/author/books")
						.header("Authorization", "Bearer " + author)
						.contentType(MediaType.APPLICATION_JSON)
						.content(bookJson("9788800000003", "Le citta invisibili", authorCard.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("DRAFT"))
				.andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		// i miei libri
		mockMvc.perform(get("/api/author/books").header("Authorization", "Bearer " + author))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1));

		// submit -> PENDING
		mockMvc.perform(post("/api/author/books/" + id + "/submit")
						.header("Authorization", "Bearer " + author))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PENDING"));

		// admin approva -> APPROVED
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));
		mockMvc.perform(post("/api/admin/books/" + id + "/approve")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("APPROVED"));
	}

	@Test
	void adminReject_pendingBook_withReason() throws Exception {
		User authorUser = saveUser("autore", UserRole.AUTHOR);
		authorCard.setUser(authorUser);
		authorRepo.save(authorCard);
		String author = jwtService.generateAccessToken(authorUser);

		MvcResult created = mockMvc.perform(post("/api/author/books")
						.header("Authorization", "Bearer " + author)
						.contentType(MediaType.APPLICATION_JSON)
						.content(bookJson("9788800000004", "Marcovaldo", authorCard.getId())))
				.andExpect(status().isCreated()).andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(post("/api/author/books/" + id + "/submit")
				.header("Authorization", "Bearer " + author)).andExpect(status().isOk());

		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));
		mockMvc.perform(post("/api/admin/books/" + id + "/reject")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"reason\": \"Descrizione insufficiente\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("REJECTED"))
				.andExpect(jsonPath("$.rejectionReason").value("Descrizione insufficiente"));
	}
}
