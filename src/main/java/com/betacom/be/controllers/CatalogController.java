package com.betacom.be.controllers;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.DTO.input.CatalogFilterReq;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.CatalogSort;
import com.betacom.be.services.interfaces.ICatalogServices;

import lombok.RequiredArgsConstructor;

/**
 * Catalogo pubblico: tutti gli endpoint sono GET e non richiedono login
 * (SecurityConfig lascia liberi GET /api/books/** e GET /api/authors/**).
 * Se la richiesta ha un token valido, lo usiamo per capire chi guarda.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {

	private final ICatalogServices catalogS;

	/**
	 * Elenco del catalogo (RF-CTLG-1..4). Esempio:
	 * GET /api/books?q=eco&format=PHYSICAL&sort=PRICE_ASC&page=0&size=12
	 * I parametri della query string riempiono i campi di CatalogFilterReq;
	 * @ParameterObject serve solo a Swagger per mostrarli uno per uno.
	 */
	@GetMapping("/books")
	public ResponseEntity<Page<BookDTO>> search(@ParameterObject CatalogFilterReq filter) {
		return ResponseEntity.ok(catalogS.search(filter));
	}

	/**
	 * Dettaglio libro (RF-CTLG-5).
	 * jwt e' null per un visitatore non loggato: per questo non usiamo
	 * l'expression claims['userId'], che su un utente anonimo andrebbe in errore.
	 */
	@GetMapping("/books/{id}")
	public ResponseEntity<BookDTO> getDetail(@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		Long userId = (jwt == null) ? null : jwt.getClaim("userId");
		boolean admin = jwt != null && "ADMIN".equals(jwt.getClaimAsString("role"));
		return ResponseEntity.ok(catalogS.getDetail(id, userId, admin));
	}

	/**
	 * Libri di un autore per la sua pagina pubblica (RF-APROF-5). Esempio:
	 * GET /api/authors/3/books?sort=NEWEST&page=0&size=12
	 * Angular fa due chiamate: GET /api/authors/3 (scheda) e questa (libri).
	 */
	@GetMapping("/authors/{id}/books")
	public ResponseEntity<Page<BookDTO>> getAuthorBooks(@PathVariable Long id,
			@RequestParam(required = false) CatalogSort sort,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size) {
		return ResponseEntity.ok(catalogS.getAuthorBooks(id, sort, page, size));
	}
}