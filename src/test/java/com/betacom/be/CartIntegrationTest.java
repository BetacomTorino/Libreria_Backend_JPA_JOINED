package com.betacom.be;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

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
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.models.Address;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Category;
import com.betacom.be.models.Language;
import com.betacom.be.models.Order;
import com.betacom.be.models.OrderItem;
import com.betacom.be.models.Rental;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRepository;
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
class CartIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private IUserRepository userRepo;

	@Autowired
	private IAuthorRepository authorRepo;

	@Autowired
	private ILanguageRepository languageRepo;

	@Autowired
	private ICategoryRepository categoryRepo;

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

	private Language italian;
	private Category fiction;

	@BeforeEach
	void setUp() {
		rentalRepo.deleteAll();
		cartRepo.deleteAll();
		orderRepo.deleteAll();
		bookRepo.deleteAll();
		authorRepo.deleteAll();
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

	@Test
	void unauthenticatedAccessToCartReturns401() throws Exception {
		mockMvc.perform(get("/api/cart"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("unauthorized"));
	}

	@Test
	void physicalPurchaseCrudMergesQuantityChecksStockAndClearsCart() throws Exception {
		User mario = saveUser("mario", "mario@example.com", UserRole.USER);
		String marioToken = jwtService.generateAccessToken(mario);

		Book physical = savePhysicalBook("9788800001001", "Il Nome della Rosa", 4,
				new BigDecimal("20.00"), new BigDecimal("5.00"));

		// Aggiunta iniziale (qty = 2)
		MvcResult created = mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 2
								}
								""".formatted(physical.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.bookId").value(physical.getId()))
				.andExpect(jsonPath("$.quantity").value(2))
				.andExpect(jsonPath("$.unitPrice").value(20.00))
				.andExpect(jsonPath("$.subtotal").value(40.00))
				.andReturn();

		Long cartItemId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		// Seconda aggiunta dello stesso libro: somma la quantita' (2 + 1 = 3)
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 1
								}
								""".formatted(physical.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(cartItemId))
				.andExpect(jsonPath("$.quantity").value(3))
				.andExpect(jsonPath("$.subtotal").value(60.00));

		// Supera le copie disponibili (3 + 2 = 5 > 4) -> 409
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 2
								}
								""".formatted(physical.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("cart_insufficient_copies"));

		// Aggiorna quantita' a 4
		mockMvc.perform(put("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "id": %d,
								  "quantity": 4
								}
								""".formatted(cartItemId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(4))
				.andExpect(jsonPath("$.subtotal").value(80.00));

		// Lista carrello
		mockMvc.perform(get("/api/cart")
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(cartItemId));

		// Un altro utente non puo' eliminare la riga di mario -> 404
		User luigi = saveUser("luigi", "luigi@example.com", UserRole.USER);
		String luigiToken = jwtService.generateAccessToken(luigi);

		mockMvc.perform(delete("/api/cart/{id}", cartItemId)
						.header("Authorization", "Bearer " + luigiToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("cart_item_not_found"));

		// Rimozione singola riga da parte di mario -> 204
		mockMvc.perform(delete("/api/cart/{id}", cartItemId)
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isNoContent());

		assertThat(cartRepo.findByUserIdOrderByCreatedAtAsc(mario.getId())).isEmpty();

		// Aggiunge di nuovo e svuota tutto il carrello
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 1
								}
								""".formatted(physical.getId())))
				.andExpect(status().isCreated());

		mockMvc.perform(delete("/api/cart")
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isNoContent());

		assertThat(cartRepo.findByUserIdOrderByCreatedAtAsc(mario.getId())).isEmpty();
	}

	@Test
	void digitalPurchaseEnforcesSingleCopyNoDuplicatesAndNoRepurchase() throws Exception {
		User mario = saveUser("mario", "mario@example.com", UserRole.USER);
		String marioToken = jwtService.generateAccessToken(mario);

		Book ebook = saveEbook("9788800001002", "Clean Code",
				new BigDecimal("15.00"), new BigDecimal("4.00"));

		// Quantita' > 1 -> 400
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 2
								}
								""".formatted(ebook.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("cart_digital_single_copy"));

		// Aggiunta valida
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 1
								}
								""".formatted(ebook.getId())))
				.andExpect(status().isCreated());

		// Seconda aggiunta dello stesso ebook -> 409
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 1
								}
								""".formatted(ebook.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("cart_digital_already_in_cart"));

		// Checkout -> poi tentativo di rimetterlo nel carrello -> 409 already purchased
		mockMvc.perform(post("/api/orders/checkout")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"cardNumber\":\"4111111111111111\"}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 1
								}
								""".formatted(ebook.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("cart_digital_already_purchased"));
	}

	@Test
	void rejectsUnapprovedBookAndAuthorsOwnBook() throws Exception {
		User autoreUser = saveUser("autore", "autore@example.com", UserRole.AUTHOR);
		String autoreToken = jwtService.generateAccessToken(autoreUser);

		Author author = new Author();
		author.setFirstName("Mario");
		author.setLastName("Rossi");
		author.setUser(autoreUser);
		author = authorRepo.save(author);

		Book ownBook = buildPhysicalBook("9788800001003", "Il Mio Libro", 5,
				new BigDecimal("18.00"), new BigDecimal("4.00"));
		ownBook.getAuthors().add(author);
		ownBook = bookRepo.save(ownBook);

		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + autoreToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 1
								}
								""".formatted(ownBook.getId())))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("cart_own_book_not_allowed"));

		User cliente = saveUser("cliente", "cliente@example.com", UserRole.USER);
		String clienteToken = jwtService.generateAccessToken(cliente);

		Book draftBook = savePhysicalBook("9788800001004", "Bozza", 5,
				new BigDecimal("18.00"), new BigDecimal("4.00"));
		draftBook.setStatus(BooksStatus.DRAFT);
		draftBook = bookRepo.save(draftBook);

		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + clienteToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "PURCHASE",
								  "quantity": 1
								}
								""".formatted(draftBook.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("cart_book_not_available"));
	}

	@Test
	void rentalAndRenewalValidationRulesWork() throws Exception {
		User mario = saveUser("mario", "mario@example.com", UserRole.USER);
		String marioToken = jwtService.generateAccessToken(mario);

		Book ebook = saveEbook("9788800001005", "Dune Ebook",
				new BigDecimal("12.00"), new BigDecimal("3.00"));

		// Noleggio con quantita' > 1 -> 400
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "RENTAL",
								  "quantity": 2
								}
								""".formatted(ebook.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("cart_rental_single_copy"));

		// Crea un noleggio ACTIVE con scadenza tra 10 giorni (fuori dalla finestra di 5 giorni)
		Rental activeRental = saveActiveRental(mario, ebook, Instant.now().plus(10, ChronoUnit.DAYS));

		// Nuovo noleggio mentre uno e' gia' in corso -> 409
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "RENTAL",
								  "quantity": 1
								}
								""".formatted(ebook.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("cart_rental_already_in_progress"));

		// Rinnovo fuori finestra -> 409
		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "RENTAL",
								  "quantity": 1,
								  "renewalOfRentalId": %d
								}
								""".formatted(ebook.getId(), activeRental.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("cart_renewal_outside_window"));

		// Sposta la scadenza dentro la finestra (tra 2 giorni) -> rinnovo valido!
		activeRental.setDueAt(Instant.now().plus(2, ChronoUnit.DAYS));
		rentalRepo.save(activeRental);

		mockMvc.perform(post("/api/cart")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookId": %d,
								  "type": "RENTAL",
								  "quantity": 1,
								  "renewalOfRentalId": %d
								}
								""".formatted(ebook.getId(), activeRental.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.renewalOfRentalId").value(activeRental.getId()))
				.andExpect(jsonPath("$.unitPrice").value(3.00));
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

	private Book buildPhysicalBook(String isbn, String title, int copies,
			BigDecimal purchasePrice, BigDecimal rentalPrice) {
		Book b = new Book();
		b.setIsbn(isbn);
		b.setTitle(title);
		b.setDescription("Descrizione di " + title);
		b.setFormat(BookFormat.PHYSICAL);
		b.setLanguage(italian);
		b.setCategory(fiction);
		b.setPublisher("Editore Test");
		b.setPublicationDate(LocalDate.of(2024, 1, 15));
		b.setPurchasePrice(purchasePrice);
		b.setRentalPrice(rentalPrice);
		b.setStatus(BooksStatus.APPROVED);
		b.setCreatedAt(Instant.now());
		b.setPageCount(250);
		b.setAvailableCopies(copies);
		return b;
	}

	private Book savePhysicalBook(String isbn, String title, int copies,
			BigDecimal purchasePrice, BigDecimal rentalPrice) {
		return bookRepo.save(buildPhysicalBook(isbn, title, copies, purchasePrice, rentalPrice));
	}

	private Book saveEbook(String isbn, String title,
			BigDecimal purchasePrice, BigDecimal rentalPrice) {
		Book b = new Book();
		b.setIsbn(isbn);
		b.setTitle(title);
		b.setDescription("Descrizione di " + title);
		b.setFormat(BookFormat.EBOOK);
		b.setLanguage(italian);
		b.setCategory(fiction);
		b.setPublisher("Editore Test");
		b.setPublicationDate(LocalDate.of(2024, 1, 15));
		b.setPurchasePrice(purchasePrice);
		b.setRentalPrice(rentalPrice);
		b.setStatus(BooksStatus.APPROVED);
		b.setCreatedAt(Instant.now());
		b.setPageCount(200);
		b.setFilePath("/files/" + isbn + ".pdf");
		return bookRepo.save(b);
	}

	private Rental saveActiveRental(User user, Book book, Instant dueAt) {
		Order order = new Order();
		order.setUser(user);
		order.setCreatedAt(Instant.now().minus(20, ChronoUnit.DAYS));
		order.setStatus(OrderStatus.PAID);
		order.setTotalAmount(book.getRentalPrice());
		order.setCardLast4("1111");

		OrderItem item = new OrderItem();
		item.setBook(book);
		item.setType(ItemType.RENTAL);
		item.setQuantity(1);
		item.setUnitPrice(book.getRentalPrice());
		order.addItem(item);

		order = orderRepo.saveAndFlush(order);

		Rental rental = new Rental();
		rental.setOrderItem(order.getItems().get(0));
		rental.setUser(user);
		rental.setBook(book);
		rental.setStatus(RentalStatus.ACTIVE);
		rental.setStartAt(Instant.now().minus(20, ChronoUnit.DAYS));
		rental.setDueAt(dueAt);
		return rentalRepo.save(rental);
	}
}