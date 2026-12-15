package com.betacom.be;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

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
class OrderIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private IUserRepository userRepo;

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
	void checkoutCreatesOrderItemsAndRentalAndCancelRestoresStockWithoutDoubleIncrement() throws Exception {
		User mario = saveUser("mario", "mario@example.com", UserRole.USER);
		String marioToken = jwtService.generateAccessToken(mario);

		Book physicalToBuy = savePhysicalBook("9788800000001", "Il Nome della Rosa", 5,
				new BigDecimal("20.00"), new BigDecimal("5.00"));
		Book ebook = saveEbook("9788800000002", "Clean Code",
				new BigDecimal("15.00"), new BigDecimal("4.00"));
		Book physicalToRent = savePhysicalBook("9788800000003", "Dune", 3,
				new BigDecimal("25.00"), new BigDecimal("6.00"));

		addToCart(mario, physicalToBuy, ItemType.PURCHASE, 2);
		addToCart(mario, ebook, ItemType.PURCHASE, 1);
		addToCart(mario, physicalToRent, ItemType.RENTAL, 1);

		String checkoutBody = """
				{
				  "cardNumber": "4111111111111111",
				  "deliveryMethod": "SHIPPING",
				  "shippingStreet": "Via Roma 10",
				  "shippingCity": "Torino",
				  "shippingZipCode": "10100",
				  "shippingProvince": "to"
				}
				""";

		// 1. Checkout -> 201 Created, totale = 2*20 + 1*15 + 1*6 = 61.00
		MvcResult checkoutResult = mockMvc.perform(post("/api/orders/checkout")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(checkoutBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PAID"))
				.andExpect(jsonPath("$.cardLast4").value("1111"))
				.andExpect(jsonPath("$.totalAmount").value(61.00))
				.andExpect(jsonPath("$.deliveryMethod").value("SHIPPING"))
				.andExpect(jsonPath("$.shippingProvince").value("TO"))
				.andExpect(jsonPath("$.items.length()").value(3))
				.andReturn();

		Long orderId = objectMapper.readTree(checkoutResult.getResponse().getContentAsString())
				.get("id").asLong();

		// Carrello svuotato, scorte scalate e Rental creato come RESERVED
		assertThat(cartRepo.findByUserIdOrderByCreatedAtAsc(mario.getId())).isEmpty();
		assertThat(bookRepo.findById(physicalToBuy.getId()).orElseThrow().getAvailableCopies()).isEqualTo(3);
		assertThat(bookRepo.findById(physicalToRent.getId()).orElseThrow().getAvailableCopies()).isEqualTo(2);

		List<Rental> rentals = rentalRepo.findByUserIdOrderByIdDesc(mario.getId());
		assertThat(rentals).hasSize(1);
		assertThat(rentals.get(0).getStatus()).isEqualTo(RentalStatus.RESERVED);

		// 2. Lettura ordini utente
		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		mockMvc.perform(get("/api/orders/" + orderId)
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(orderId));

		// 3. Annullamento ordine -> ripristina copie esatte (5 e 3, senza doppio incremento!) e termina Rental
		mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
						.header("Authorization", "Bearer " + marioToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"));

		assertThat(bookRepo.findById(physicalToBuy.getId()).orElseThrow().getAvailableCopies()).isEqualTo(5);
		assertThat(bookRepo.findById(physicalToRent.getId()).orElseThrow().getAvailableCopies()).isEqualTo(3);
		assertThat(rentalRepo.findById(rentals.get(0).getId()).orElseThrow().getStatus())
				.isEqualTo(RentalStatus.TERMINATED);
	}

	@Test
	void userIsolationAndAdminStatusTransitions() throws Exception {
		User mario = saveUser("mario", "mario@example.com", UserRole.USER);
		User luigi = saveUser("luigi", "luigi@example.com", UserRole.USER);
		User admin = saveUser("admin", "admin@example.com", UserRole.ADMIN);

		String marioToken = jwtService.generateAccessToken(mario);
		String luigiToken = jwtService.generateAccessToken(luigi);
		String adminToken = jwtService.generateAccessToken(admin);

		Book book = savePhysicalBook("9788800000010", "1984", 4,
				new BigDecimal("18.00"), new BigDecimal("5.00"));
		addToCart(mario, book, ItemType.PURCHASE, 1);

		MvcResult created = mockMvc.perform(post("/api/orders/checkout")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "cardNumber": "4222222222222222",
								  "deliveryMethod": "SHIPPING"
								}
								"""))
				.andExpect(status().isCreated())
				.andReturn();

		Long orderId = objectMapper.readTree(created.getResponse().getContentAsString())
				.get("id").asLong();

		// Un altro utente non può vedere né annullare l'ordine di Mario -> 404
		mockMvc.perform(get("/api/orders/" + orderId)
						.header("Authorization", "Bearer " + luigiToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("order_not_found"));

		mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
						.header("Authorization", "Bearer " + luigiToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("order_not_found"));

		// Un USER non può cambiare stato tramite endpoint admin -> 403
		mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"SHIPPED\"}"))
				.andExpect(status().isForbidden());

		// Admin avanza: PAID -> SHIPPED -> DELIVERED -> COMPLETED
		mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"SHIPPED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SHIPPED"));

		mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"DELIVERED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DELIVERED"));

		mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"COMPLETED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("COMPLETED"));

		// Da COMPLETED non è più possibile annullare -> 409 Conflict
		mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"CANCELLED\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("order_cancel_only_paid"));
	}

	@Test
	void checkoutRejectsEmptyCartAndDuplicateDigitalPurchase() throws Exception {
		User mario = saveUser("mario", "mario@example.com", UserRole.USER);
		String marioToken = jwtService.generateAccessToken(mario);

		// 1. Carrello vuoto -> 400 Bad Request
		mockMvc.perform(post("/api/orders/checkout")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"cardNumber\":\"4111111111111111\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("order_cart_empty"));

		// 2. Acquisto ebook ok la prima volta, poi 409 Conflict se riacquistato
		Book ebook = saveEbook("9788800000020", "Effective Java",
				new BigDecimal("30.00"), new BigDecimal("7.00"));
		addToCart(mario, ebook, ItemType.PURCHASE, 1);

		mockMvc.perform(post("/api/orders/checkout")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"cardNumber\":\"4111111111111111\"}"))
				.andExpect(status().isCreated());

		addToCart(mario, ebook, ItemType.PURCHASE, 1);

		mockMvc.perform(post("/api/orders/checkout")
						.header("Authorization", "Bearer " + marioToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"cardNumber\":\"4111111111111111\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("order_digital_already_purchased"));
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

	private Book savePhysicalBook(String isbn, String title, int copies,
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
		return bookRepo.save(b);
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

	private CartItem addToCart(User user, Book book, ItemType type, int qty) {
		CartItem ci = new CartItem();
		ci.setUser(user);
		ci.setBook(book);
		ci.setType(type);
		ci.setQuantity(qty);
		ci.setCreatedAt(Instant.now());
		return cartRepo.save(ci);
	}
}