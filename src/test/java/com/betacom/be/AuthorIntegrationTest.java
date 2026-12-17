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
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Category;
import com.betacom.be.models.Language;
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

	/* ---------- scenari piu' pesanti ---------- */

	/** Un autore con libri collegati (book_authors) non e' eliminabile. */
	@Test
	void deleteAuthorWithBooks_returns409() throws Exception {
		createUser("admin", UserRole.ADMIN);
		String admin = tokenFor("admin");
		Author a = saveAuthor("Italo", "Calvino");
		saveBookWithAuthor(a);

		mockMvc.perform(delete("/api/admin/authors/" + a.getId())
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("author_has_books"));
	}

	/** /author/me: un utente collegato a una scheda la ottiene; uno non collegato riceve 404. */
	@Test
	void authorMe_returnsLinkedProfile_andUnlinkedUserGets404() throws Exception {
		User autoreUser = createUser("autore", UserRole.AUTHOR);
		Author a = saveAuthor("Andrea", "Camilleri");
		a.setUser(autoreUser);
		authorRepository.save(a);

		String autoreToken = tokenFor("autore");
		mockMvc.perform(get("/api/author/me")
						.header("Authorization", "Bearer " + autoreToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.lastName").value("Camilleri"))
				.andExpect(jsonPath("$.hasAccount").value(true))
				.andExpect(jsonPath("$.userId").value(autoreUser.getId()));

		// ruolo AUTHOR ma senza scheda collegata: supera la security su /api/author/** e colpisce il 404 del service
		createUser("senzascheda", UserRole.AUTHOR);
		String senzaSchedaToken = tokenFor("senzascheda");
		mockMvc.perform(get("/api/author/me")
						.header("Authorization", "Bearer " + senzaSchedaToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("author_not_found"));
	}

	/** Ciclo completo admin: biografia persistita, dettaglio pubblico, ricerca sul nome aggiornato, delete. */
	@Test
	void adminFullLifecycle_biographyPersisted_andSearchFindsUpdated() throws Exception {
		createUser("admin", UserRole.ADMIN);
		String admin = tokenFor("admin");

		MvcResult created = mockMvc.perform(post("/api/admin/authors")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"firstName\":\"Primo\",\"lastName\":\"Levi\",\"biography\":\"Scrittore torinese\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.biography").value("Scrittore torinese"))
				.andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		// la biografia e' visibile nel dettaglio pubblico
		mockMvc.perform(get("/api/authors/" + id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.biography").value("Scrittore torinese"));

		// update del cognome
		mockMvc.perform(put("/api/admin/authors")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":" + id + ",\"firstName\":\"Primo\",\"lastName\":\"Levino\"}"))
				.andExpect(status().isOk());

		// la ricerca trova il cognome aggiornato
		mockMvc.perform(get("/api/authors/search").param("q", "levino"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].lastName").value("Levino"));

		// delete -> non piu' trovato
		mockMvc.perform(delete("/api/admin/authors/" + id)
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/authors/" + id))
				.andExpect(status().isNotFound());
	}

	@Test
	void update_nonExistentAuthor_returns404() throws Exception {
		createUser("admin", UserRole.ADMIN);
		String admin = tokenFor("admin");
		mockMvc.perform(put("/api/admin/authors")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":999999,\"firstName\":\"X\",\"lastName\":\"Y\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("author_not_found"));
	}

	/** Crea un libro fisico APPROVED collegato all'autore (serve per la regola "autore con libri"). */
	private Book saveBookWithAuthor(Author author) {
		Language lang = new Language();
		lang.setLang("Italiano");
		lang = languageRepository.save(lang);

		Category cat = new Category();
		cat.setName("Narrativa");
		cat = categoryRepository.save(cat);

		Book b = new Book();
		b.setIsbn("9788800000800");
		b.setTitle("Libro dell'autore");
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
		b.getAuthors().add(author);
		return bookRepository.save(b);
	}
}
