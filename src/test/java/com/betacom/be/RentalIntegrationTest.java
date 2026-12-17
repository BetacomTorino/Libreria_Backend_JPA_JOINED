package com.betacom.be;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.models.Address;
import com.betacom.be.models.Book;
import com.betacom.be.models.CartItem;
import com.betacom.be.models.Category;
import com.betacom.be.models.Language;
import com.betacom.be.models.Rental;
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

/**
 * Integration test (MockMvc + H2) degli endpoint Rental.
 * Il noleggio viene creato in modo realistico: checkout di un carrello con riga RENTAL -> Rental RESERVED.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RentalIntegrationTest {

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

	private Language italian;
	private Category fiction;
	private long lastBookId; // id dell'ultimo libro creato da createReservedRental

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

		italian = new Language();
		italian.setLang("Italiano");
		italian = languageRepo.save(italian);

		fiction = new Category();
		fiction.setName("Narrativa");
		fiction = categoryRepo.save(fiction);
	}

	/* ===================== HELPER ===================== */

	private User saveUser(String username, UserRole role) {
		User u = new User();
		u.setUsername(username);
		u.setEmail(username + "@example.com");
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

	private Book savePhysicalBook(String isbn, String title) {
		Book b = new Book();
		b.setIsbn(isbn);
		b.setTitle(title);
		b.setDescription("Descrizione di " + title);
		b.setFormat(BookFormat.PHYSICAL);
		b.setLanguage(italian);
		b.setCategory(fiction);
		b.setPublisher("Editore Test");
		b.setPublicationDate(LocalDate.of(2024, 1, 15));
		b.setPurchasePrice(new BigDecimal("20.00"));
		b.setRentalPrice(new BigDecimal("5.00"));
		b.setStatus(BooksStatus.APPROVED);
		b.setCreatedAt(Instant.now());
		b.setPageCount(250);
		b.setAvailableCopies(3);
		return bookRepo.save(b);
	}

	/** Crea un noleggio RESERVED per l'utente tramite checkout di una riga RENTAL; ritorna l'id del Rental. */
	private long createReservedRental(User user, String isbn) throws Exception {
		Book book = savePhysicalBook(isbn, "Dune");
		this.lastBookId = book.getId();
		CartItem ci = new CartItem();
		ci.setUser(user);
		ci.setBook(book);
		ci.setType(ItemType.RENTAL);
		ci.setQuantity(1);
		ci.setCreatedAt(Instant.now());
		cartRepo.save(ci);

		mockMvc.perform(post("/api/orders/checkout")
						.header("Authorization", "Bearer " + jwtService.generateAccessToken(user))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"cardNumber\":\"4111111111111111\"}"))
				.andExpect(status().isCreated());

		List<Rental> rentals = rentalRepo.findByUserIdOrderByIdDesc(user.getId());
		return rentals.get(0).getId();
	}

	/* ===================== TEST ===================== */

	@Test
	void userSeesOwnRental_andOtherUserGets404() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		User luigi = saveUser("luigi", UserRole.USER);
		long rentalId = createReservedRental(mario, "9788800000101");

		String marioToken = jwtService.generateAccessToken(mario);
		String luigiToken = jwtService.generateAccessToken(luigi);

		mockMvc.perform(get("/api/rentals")
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].status").value("RESERVED"));

		mockMvc.perform(get("/api/rentals/" + rentalId)
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(rentalId));

		// il noleggio di un altro utente risulta "non trovato"
		mockMvc.perform(get("/api/rentals/" + rentalId)
						.header("Authorization", "Bearer " + luigiToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("rental_not_found"));
	}

	@Test
	void adminLifecycle_pickupReturn_andDoublePickupConflict() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		long rentalId = createReservedRental(mario, "9788800000102");
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		mockMvc.perform(get("/api/admin/rentals")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		// RESERVED -> ACTIVE
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/pickup")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACTIVE"));

		// secondo pickup non ammesso (non è più RESERVED)
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/pickup")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("rental_pickup_not_reserved"));

		// aggiornamento scadenza (stato ACTIVE) -> 200
		String futureDue = Instant.now().plus(10, ChronoUnit.DAYS).toString();
		mockMvc.perform(patch("/api/admin/rentals/" + rentalId + "/due-date")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"dueAt\":\"" + futureDue + "\"}"))
				.andExpect(status().isOk());

		// ACTIVE -> RETURNED
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/return")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RETURNED"));
	}

	@Test
	void userCannotAccessAdminRentals_forbidden() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		createReservedRental(mario, "9788800000103");
		String marioToken = jwtService.generateAccessToken(mario);

		mockMvc.perform(get("/api/admin/rentals")
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isForbidden());
	}

	/* ===================== SCENARI PIU' PESANTI ===================== */

	/**
	 * Reso in ritardo: calcola la penale (0.50/giorno), la si paga una volta,
	 * il secondo pagamento e' in conflitto.
	 */
	@Test
	void lateReturn_computesPenalty_payOnce_thenDoublePayConflict() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		long rentalId = createReservedRental(mario, "9788800000201");
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		// RESERVED -> ACTIVE
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/pickup")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk());

		// forzo la scadenza nel passato (2 giorni di ritardo)
		Rental r = rentalRepo.findById(rentalId).orElseThrow();
		r.setStartAt(Instant.now().minus(10, ChronoUnit.DAYS));
		r.setDueAt(Instant.now().minus(2, ChronoUnit.DAYS));
		rentalRepo.save(r);

		// return -> RETURNED con penale valorizzata
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/return")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RETURNED"))
				.andExpect(jsonPath("$.penaltyAmount").exists());

		// 0.50 * 2 giorni = 1.00 (verifica esatta lato DB, evita ambiguita' di serializzazione)
		Rental afterReturn = rentalRepo.findById(rentalId).orElseThrow();
		assertEquals(0, afterReturn.getPenaltyAmount().compareTo(new BigDecimal("1.00")));

		// pago la penale
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/penalty/pay")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.penaltyPaidAt").exists());

		// secondo pagamento -> conflitto
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/penalty/pay")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("rental_penalty_already_paid"));
	}

	/** Al reso la copia fisica torna disponibile (availableCopies += 1). */
	@Test
	void availableCopies_incrementedOnReturn() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		long rentalId = createReservedRental(mario, "9788800000202");
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/pickup")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk());

		int before = bookRepo.findById(lastBookId).orElseThrow().getAvailableCopies();

		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/return")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk());

		int after = bookRepo.findById(lastBookId).orElseThrow().getAvailableCopies();
		assertEquals(before + 1, after);
	}

	/** Il filtro admin per stato restituisce solo i noleggi nello stato richiesto. */
	@Test
	void adminFiltersByStatus_returnsOnlyMatching() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		long r1 = createReservedRental(mario, "9788800000203");
		long r2 = createReservedRental(mario, "9788800000204");
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		// pickup di r1 -> ACTIVE, r2 resta RESERVED
		mockMvc.perform(post("/api/admin/rentals/" + r1 + "/pickup")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/admin/rentals").param("status", "RESERVED")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(r2));

		mockMvc.perform(get("/api/admin/rentals").param("status", "ACTIVE")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(r1));
	}

	/** Transizioni non valide da stato RESERVED: reso, modifica scadenza e pagamento penale sono in conflitto. */
	@Test
	void invalidStateTransitions_fromReserved_returnConflicts() throws Exception {
		User mario = saveUser("mario", UserRole.USER);
		long rentalId = createReservedRental(mario, "9788800000205");
		String admin = jwtService.generateAccessToken(saveUser("admin", UserRole.ADMIN));

		// reso prima del pickup
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/return")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("rental_return_not_active"));

		// modifica scadenza in stato RESERVED
		String due = Instant.now().plus(10, ChronoUnit.DAYS).toString();
		mockMvc.perform(patch("/api/admin/rentals/" + rentalId + "/due-date")
						.header("Authorization", "Bearer " + admin)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"dueAt\":\"" + due + "\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("rental_due_date_invalid_status"));

		// pagamento di una penale inesistente
		mockMvc.perform(post("/api/admin/rentals/" + rentalId + "/penalty/pay")
						.header("Authorization", "Bearer " + admin))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("rental_no_penalty"));
	}
}
