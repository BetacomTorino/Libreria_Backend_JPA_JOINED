package com.betacom.be.services.implementations;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.betacom.be.DTO.input.BookReq;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.mapper.BookMap;
import com.betacom.be.models.Author;
import com.betacom.be.models.Book;
import com.betacom.be.models.Genre;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.ICategoryRepository;
import com.betacom.be.repositories.IGenreRepository;
import com.betacom.be.repositories.ILanguageRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IBookServices;
import com.betacom.be.services.interfaces.IFileService;
import com.betacom.be.services.interfaces.IUploadServices;
import com.betacom.be.utils.QueryUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Gestione dei libri (autori e admin).
 * Le relazioni di Book sono LAZY: ogni metodo che usa BookMap deve stare
 * dentro una transazione (open-in-view e' disattivato).
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class BookImpl implements IBookServices {

	private final IBookRepository bookRep;
	private final IUserRepository userRep;
	private final IAuthorRepository authorRep;
	private final ICategoryRepository categoryRep;
	private final ILanguageRepository languageRep;
	private final IGenreRepository genreRep;
	private final IUploadServices uploadS;
	private final IFileService fileS;

	/** RB-FILE-1: dimensione massima di un PDF o MP3. */
	private static final long MAX_CONTENT_SIZE = 100L * 1024 * 1024;

	// ===================== creazione e modifica (passo 2) =====================

	@Transactional
	@Override
	public BookDTO create(BookReq req, Long userId) {
		log.debug("create isbn={} userId={}", req.getIsbn(), userId);

		boolean admin = isAdmin(userId);

		// RB-BOOK-1: ISBN unico (409, come gli altri "esiste gia'")
		if (bookRep.existsByIsbn(req.getIsbn())) {
			throw LibreriaException.conflict("book_isbn_exists");
		}

		Book book = new Book();
		book.setCreatedAt(Instant.now());
		// RF-BOOK-9: l'admin pubblica subito; l'autore parte dalla bozza (RF-BOOK-3)
		book.setStatus(admin ? BooksStatus.APPROVED : BooksStatus.DRAFT);
		book.setFormat(req.getFormat());
		// le copie iniziali le indica chi crea (D9); poi si cambiano solo con updateStock
		book.setAvailableCopies(req.getAvailableCopies());

		applyCommonFields(book, req, admin ? null : findMyAuthor(userId));

		bookRep.save(book);
		log.debug("creato libro id={} status={}", book.getId(), book.getStatus());
		return BookMap.buildBookDTO(book, true);
	}

	@Transactional
	@Override
	public BookDTO update(BookReq req, Long userId) {
		log.debug("update bookId={} userId={}", req.getId(), userId);

		boolean admin = isAdmin(userId);
		Book book = findEditableBook(req.getId(), userId, admin);
		Author me = admin ? null : findMyAuthor(userId);

		if (bookRep.existsByIsbnAndIdNot(req.getIsbn(), book.getId())) {
			throw LibreriaException.conflict("book_isbn_exists");
		}

		if (req.getFormat() != book.getFormat()) {
			// con un file gia' caricato (PDF/MP3) il formato non puo' cambiare:
			// il file non sarebbe piu' adatto e un PHYSICAL non puo' avere file (CHECK).
			if (book.getFilePath() != null) {
				throw LibreriaException.conflict("book_format_locked");
			}
			book.setFormat(req.getFormat());
			// cambiando formato le copie si prendono dalla richiesta (null se digitale)
			book.setAvailableCopies(req.getAvailableCopies());
		}
		// stesso formato: availableCopies della richiesta si ignora,
		// il magazzino si cambia solo con updateStock (RF-BOOK-10)

		applyCommonFields(book, req, me);

		markModifiedByAuthor(book, admin);

		// niente save: il libro e' "managed" e Hibernate salva le modifiche
		// da solo alla fine della transazione (dirty checking)
		return BookMap.buildBookDTO(book, true);
	}

	// ===================== stato e approvazione (passo 3) =====================

	@Transactional
	@Override
	public BookDTO submit(Long bookId, Long userId) {
		log.debug("submit bookId={} userId={}", bookId, userId);

		// Solo un autore collegato invia in approvazione (l'admin non ne ha bisogno:
		// i suoi libri nascono APPROVED). Un admin senza scheda riceve 404.
		Book book = findLinkedBook(bookId, userId);

		// RF-BOOK-3 e RF-BOOK-5: si invia la bozza o il libro rifiutato e corretto
		if (book.getStatus() != BooksStatus.DRAFT && book.getStatus() != BooksStatus.REJECTED) {
			throw LibreriaException.conflict("book_not_submittable");
		}
		// RF-BOOK-2: un ebook o un audiolibro si approva solo con il file
		checkFilePresent(book);

		book.setStatus(BooksStatus.PENDING);
		// CHECK della tabella: il motivo c'e' solo quando lo stato e' REJECTED
		book.setRejectionReason(null);
		return BookMap.buildBookDTO(book, true);
	}

	@Transactional
	@Override
	public BookDTO approve(Long bookId) {
		log.debug("approve bookId={}", bookId);

		Book book = findBook(bookId);
		if (book.getStatus() != BooksStatus.PENDING) {
			throw LibreriaException.conflict("book_not_pending");
		}
		// stesso controllo di submit: un libro tornato PENDING dopo una modifica
		// (RF-BOOK-6) non passa da submit
		checkFilePresent(book);

		book.setStatus(BooksStatus.APPROVED);
		book.setRejectionReason(null);
		return BookMap.buildBookDTO(book, true);
	}

	@Transactional
	@Override
	public BookDTO reject(Long bookId, String reason) {
		log.debug("reject bookId={}", bookId);

		Book book = findBook(bookId);
		if (book.getStatus() != BooksStatus.PENDING) {
			throw LibreriaException.conflict("book_not_pending");
		}

		book.setStatus(BooksStatus.REJECTED);
		// il motivo arriva gia' validato (@NotBlank in BookRejectReq)
		book.setRejectionReason(reason.trim());
		return BookMap.buildBookDTO(book, true);
	}

	@Transactional
	@Override
	public BookDTO withdraw(Long bookId, Long userId) {
		log.debug("withdraw bookId={} userId={}", bookId, userId);

		// RF-BOOK-7: ritira un autore collegato o l'admin
		Book book = isAdmin(userId) ? findBook(bookId) : findLinkedBook(bookId, userId);

		// diagramma §7.1: si ritira solo dal catalogo, cioe' un libro APPROVED.
		// Una bozza o un libro rifiutato senza storico si elimina (passo 4).
		if (book.getStatus() != BooksStatus.APPROVED) {
			throw LibreriaException.conflict("book_not_approved");
		}

		// RB-BOOK-7: acquisti digitali e noleggi in corso restano validi;
		// il libro sparisce solo dal catalogo (che mostra gli APPROVED).
		book.setStatus(BooksStatus.WITHDRAWN);
		return BookMap.buildBookDTO(book, true);
	}

	// ===================== eliminazione e magazzino (passo 4) =====================

	@Transactional
	@Override
	public void delete(Long bookId, Long userId) {
		log.debug("delete bookId={} userId={}", bookId, userId);

		// RF-BOOK-8: elimina un autore collegato o l'admin
		Book book = isAdmin(userId) ? findBook(bookId) : findLinkedBook(bookId, userId);

		// solo bozze e libri rifiutati; un libro che e' stato in catalogo si ritira
		if (book.getStatus() != BooksStatus.DRAFT && book.getStatus() != BooksStatus.REJECTED) {
			throw LibreriaException.conflict("book_not_deletable");
		}
		// un libro rifiutato puo' essere stato APPROVED in passato (RF-BOOK-6):
		// se ha storico non si elimina (RB-BOOK-7)
		if (bookRep.hasHistory(bookId)) {
			throw LibreriaException.conflict("book_has_history");
		}

		// Hibernate cancella anche le righe di book_authors e book_genres;
		// il database cancella le righe dei carrelli (ON DELETE CASCADE).
		String coverPath = book.getCoverPath();
		String filePath = book.getFilePath();
		bookRep.delete(book);
		log.debug("eliminato libro id={}", bookId);

		// i file su disco si cancellano solo se nessun altro libro li usa
		deleteCoverQuietly(coverPath, bookId);
		deleteFileQuietly(filePath, bookId);
	}

	@Transactional
	@Override
	public BookDTO updateStock(Long bookId, int copies) {
		log.debug("updateStock bookId={} copies={}", bookId, copies);

		Book book = findBook(bookId);
		// solo i libri fisici hanno copie (CHECK della tabella)
		if (book.getFormat() != BookFormat.PHYSICAL) {
			throw LibreriaException.conflict("book_not_physical");
		}

		// RF-BOOK-10: l'admin imposta il numero di copie (gia' validato >= 0)
		book.setAvailableCopies(copies);
		return BookMap.buildBookDTO(book, true);
	}

	// ===================== file (servizi di Manuel) =====================

	@Transactional
	@Override
	public BookDTO uploadCover(Long bookId, MultipartFile file, Long userId) {
		log.debug("uploadCover bookId={} userId={}", bookId, userId);

		boolean admin = isAdmin(userId);
		Book book = findEditableBook(bookId, userId, admin);

		// UploadImpl controlla che sia davvero un'immagine JPG/PNG di massimo 5 MB
		// e segnala i problemi con IllegalArgumentException: la trasformiamo in 400.
		String newPath;
		try {
			newPath = uploadS.saveCover(file);
		} catch (IllegalArgumentException e) {
			log.debug("copertina rifiutata: {}", e.getMessage());
			throw new LibreriaException("book_cover_invalid");
		}

		String oldPath = book.getCoverPath();
		book.setCoverPath(newPath);
		markModifiedByAuthor(book, admin);
		deleteCoverQuietly(oldPath, bookId);
		return BookMap.buildBookDTO(book, true);
	}

	@Transactional
	@Override
	public BookDTO uploadContent(Long bookId, MultipartFile file, Long userId) {
		log.debug("uploadContent bookId={} userId={}", bookId, userId);

		boolean admin = isAdmin(userId);
		Book book = findEditableBook(bookId, userId, admin);

		// RF-BOOK-2: solo ebook (PDF) e audiolibri (MP3) hanno un file
		if (book.getFormat() == BookFormat.PHYSICAL) {
			throw LibreriaException.conflict("book_file_not_allowed");
		}
		checkContent(file, book.getFormat());

		String newPath = fileS.saveFile(file, book.getFormat());

		String oldPath = book.getFilePath();
		book.setFilePath(newPath);
		markModifiedByAuthor(book, admin);
		deleteFileQuietly(oldPath, bookId);
		return BookMap.buildBookDTO(book, true);
	}

	// ===================== elenchi =====================

	@Transactional(readOnly = true)
	@Override
	public Page<BookDTO> listMine(Long userId, Integer page, Integer size) {
		log.debug("listMine userId={} page={} size={}", userId, page, size);

		// L'account deve avere una scheda autore collegata
		// (un admin senza scheda non ha "libri suoi").
		Author me = authorRep.findByUserId(userId)
				.orElseThrow(() -> LibreriaException.notFound("author_not_found"));

		// Piu' recenti prima. L'autore vede anche il motivo del rifiuto (RF-BOOK-4).
		Sort sort = Sort.by(Direction.DESC, "createdAt").and(Sort.by(Direction.DESC, "id"));
		Page<Book> books = bookRep.findByAuthorsId(me.getId(), QueryUtils.pageOf(page, size, sort));
		return books.map(b -> BookMap.buildBookDTO(b, true));
	}

	@Transactional(readOnly = true)
	@Override
	public Page<BookDTO> listPending(Integer page, Integer size) {
		log.debug("listPending page={} size={}", page, size);

		// Coda di approvazione: prima i libri in attesa da piu' tempo.
		Sort sort = Sort.by(Direction.ASC, "createdAt").and(Sort.by(Direction.ASC, "id"));
		Page<Book> books = bookRep.findByStatus(BooksStatus.PENDING, QueryUtils.pageOf(page, size, sort));
		return books.map(b -> BookMap.buildBookDTO(b));
	}

	@Transactional(readOnly = true)
	@Override
	public Page<BookDTO> listForAdmin(BooksStatus status, BookFormat format, String q, Integer page, Integer size) {
		log.debug("listForAdmin status={} format={} q={} page={} size={}", status, format, q, page, size);

		Sort sort = Sort.by(Direction.ASC, "title").and(Sort.by(Direction.ASC, "id"));
		Page<Book> books = bookRep.searchForAdmin(status, format, QueryUtils.likePattern(q),
				QueryUtils.pageOf(page, size, sort));
		// L'admin vede tutto, compreso il motivo del rifiuto.
		return books.map(b -> BookMap.buildBookDTO(b, true));
	}

	// ===================== metodi di supporto =====================

	/** Il ruolo si legge dal database: e' sempre aggiornato, anche se il token e' vecchio. */
	private boolean isAdmin(Long userId) {
		return userRep.findById(userId)
				.orElseThrow(() -> LibreriaException.notFound("user_not_found"))
				.getRole() == UserRole.ADMIN;
	}

	private Book findBook(Long bookId) {
		return bookRep.findById(bookId)
				.orElseThrow(() -> LibreriaException.notFound("book_not_found"));
	}

	/** Libro di cui l'utente e' autore collegato; per gli altri 404, come nel dettaglio. */
	private Book findLinkedBook(Long bookId, Long userId) {
		Book book = findBook(bookId);
		if (!bookRep.existsByIdAndAuthorsUserId(bookId, userId)) {
			throw LibreriaException.notFound("book_not_found");
		}
		return book;
	}

	/**
	 * Libro che l'utente puo' modificare (RB-BOOK-4): l'admin tutti,
	 * l'autore solo i suoi e non quelli ritirati (nessuna transizione da WITHDRAWN, §7.1).
	 */
	private Book findEditableBook(Long bookId, Long userId, boolean admin) {
		if (admin) {
			return findBook(bookId);
		}
		Book book = findLinkedBook(bookId, userId);
		if (book.getStatus() == BooksStatus.WITHDRAWN) {
			throw LibreriaException.conflict("book_withdrawn");
		}
		return book;
	}

	/**
	 * RF-BOOK-6: un libro approvato modificato da un autore esce dal catalogo.
	 * Le modifiche dell'admin non cambiano lo stato (RF-BOOK-9).
	 * DRAFT, PENDING e REJECTED restano come sono: si (ri)presenta con submit.
	 */
	private void markModifiedByAuthor(Book book, boolean admin) {
		if (!admin && book.getStatus() == BooksStatus.APPROVED) {
			book.setStatus(BooksStatus.PENDING);
		}
	}

	/**
	 * RF-BOOK-2 e RB-FILE-1: PDF per gli ebook, MP3 per gli audiolibri, massimo 100 MB.
	 * Non ci fidiamo solo dell'estensione: leggiamo i primi byte del file
	 * ("firma" del formato), che un file rinominato non puo' falsificare.
	 */
	private void checkContent(MultipartFile file, BookFormat format) {
		if (file == null || file.isEmpty()) {
			throw new LibreriaException("book_file_invalid");
		}
		if (file.getSize() > MAX_CONTENT_SIZE) {
			throw new LibreriaException("file_too_large", HttpStatus.PAYLOAD_TOO_LARGE);
		}
		String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();

		byte[] head;
		try (InputStream in = file.getInputStream()) {
			head = in.readNBytes(4);
		} catch (IOException e) {
			throw new LibreriaException("book_file_invalid");
		}

		boolean ok = switch (format) {
			// un PDF comincia sempre con "%PDF"
			case EBOOK -> name.endsWith(".pdf") && startsWith(head, '%', 'P', 'D', 'F');
			// un MP3 comincia con il tag "ID3" oppure con un frame audio (11 bit a 1)
			case AUDIOBOOK -> name.endsWith(".mp3") && (startsWith(head, 'I', 'D', '3')
					|| (head.length >= 2 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xE0) == 0xE0));
			default -> false;
		};
		if (!ok) {
			throw new LibreriaException("book_file_invalid");
		}
	}

	private static boolean startsWith(byte[] data, char... prefix) {
		if (data.length < prefix.length) {
			return false;
		}
		for (int i = 0; i < prefix.length; i++) {
			if (data[i] != (byte) prefix[i]) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Cancella una copertina non piu' usata. "Quietly": se non ci riesce scrive
	 * un avviso nel log ma non blocca l'operazione (il dato nel database e' gia' giusto).
	 */
	private void deleteCoverQuietly(String coverPath, Long bookId) {
		if (coverPath == null || bookRep.existsByCoverPathAndIdNot(coverPath, bookId)) {
			return;
		}
		try {
			uploadS.deleteCover(coverPath);
		} catch (RuntimeException e) {
			log.warn("copertina {} non cancellata: {}", coverPath, e.getMessage());
		}
	}

	/** Come sopra per PDF/MP3. I file del seed sono indirizzi web: FileImpl li rifiuta e si va avanti. */
	private void deleteFileQuietly(String filePath, Long bookId) {
		if (filePath == null || bookRep.existsByFilePathAndIdNot(filePath, bookId)) {
			return;
		}
		try {
			fileS.deleteFile(filePath);
		} catch (RuntimeException e) {
			log.warn("file {} non cancellato: {}", filePath, e.getMessage());
		}
	}

	/** Ebook e audiolibri devono avere il file caricato (uploadContent). */
	private void checkFilePresent(Book book) {
		if (book.getFormat() != BookFormat.PHYSICAL && book.getFilePath() == null) {
			throw LibreriaException.conflict("book_file_missing");
		}
	}

	/** Scheda autore collegata all'account; senza scheda un autore non puo' gestire libri. */
	private Author findMyAuthor(Long userId) {
		return authorRep.findByUserId(userId)
				.orElseThrow(() -> LibreriaException.notFound("author_not_found"));
	}

	/**
	 * Campi uguali per creazione e modifica: dati, categoria, lingua, generi, autori.
	 * myAuthor: la scheda di chi scrive se e' un autore, null se e' l'admin.
	 * Formato, copie e stato li decidono create e update.
	 */
	private void applyCommonFields(Book book, BookReq req, Author myAuthor) {
		book.setIsbn(req.getIsbn());
		book.setTitle(req.getTitle().trim());
		book.setDescription(req.getDescription().trim());
		book.setPublisher(req.getPublisher().trim());
		book.setPublicationDate(req.getPublicationDate());
		book.setPurchasePrice(req.getPurchasePrice());
		book.setRentalPrice(req.getRentalPrice());
		book.setPageCount(req.getPageCount());
		book.setDurationMinutes(req.getDurationMinutes());

		book.setCategory(categoryRep.findById(req.getCategoryId())
				.orElseThrow(() -> LibreriaException.notFound("category_not_found")));
		book.setLanguage(languageRep.findById(req.getLanguageId())
				.orElseThrow(() -> LibreriaException.notFound("language_not_found")));

		// findAllById salta gli id inesistenti: se ne trova meno, qualcuno era sbagliato
		List<Genre> genres = genreRep.findAllById(req.getGenreIds());
		if (genres.size() != req.getGenreIds().size()) {
			throw LibreriaException.notFound("genre_not_found");
		}
		book.getGenres().clear();
		book.getGenres().addAll(genres);

		// RF-BOOK-1 e RB-BOOK-3: la scheda dell'autore c'e' sempre, anche se
		// la toglie dalla richiesta. Copiamo il Set per non modificare quello del DTO.
		Set<Long> authorIds = new HashSet<>(req.getAuthorIds());
		if (myAuthor != null) {
			authorIds.add(myAuthor.getId());
		}
		List<Author> authors = authorRep.findAllById(authorIds);
		if (authors.size() != authorIds.size()) {
			throw LibreriaException.notFound("author_not_found");
		}
		book.getAuthors().clear();
		book.getAuthors().addAll(authors);
	}
}