package com.betacom.be.controllers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.ItemType;
import com.betacom.be.enums.OrderStatus;
import com.betacom.be.enums.RentalStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.enums.UserStatus;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.models.Book;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.IOrderItemRepository;
import com.betacom.be.repositories.IRentalRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IFileService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final IFileService fileService;
    private final IBookRepository bookRepository;
    private final IUserRepository userRepository;
    private final IOrderItemRepository orderItemRepository;
    private final IRentalRepository rentalRepository;

    @GetMapping("/{bookId}")
    public ResponseEntity<Resource> getFile(
            @PathVariable Long bookId,
            @AuthenticationPrincipal(expression = "claims['userId']") Long userId) {

        if (userId == null) {
            throw LibreriaException.forbidden("access_denied");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> LibreriaException.notFound("user_not_found"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw LibreriaException.forbidden("user_not_active");
        }

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> LibreriaException.notFound("book_not_found"));

        if (book.getFormat() == BookFormat.PHYSICAL) {
            throw LibreriaException.conflict("book_file_not_allowed");
        }

        if (!canAccessBookFile(user, bookId)) {
            throw LibreriaException.forbidden("file_access_denied");
        }

        String filePath = book.getFilePath();
        if (filePath == null || filePath.isBlank()) {
            throw LibreriaException.notFound("file_not_found");
        }

        Resource resource = fileService.loadFile(filePath);
        MediaType contentType = resolveContentType(book, filePath);

        return ResponseEntity.ok()
                .contentType(contentType)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + resource.getFilename() + "\""
                )
                .body(resource);
    }

    private boolean canAccessBookFile(User user, Long bookId) {
        if (user.getRole() == UserRole.ADMIN) {
            return true;
        }

        Long userId = user.getId();

        // Autore collegato al libro
        if (bookRepository.existsByIdAndAuthorsUserId(bookId, userId)) {
            return true;
        }

        // Acquisto digitale valido (ordine non annullato; valido anche se il libro viene poi ritirato, RB-BOOK-7)
        if (orderItemRepository.existsByOrderUserIdAndBookIdAndTypeAndOrderStatusNot(
                userId, bookId, ItemType.PURCHASE, OrderStatus.CANCELLED)) {
            return true;
        }

        // Noleggio digitale attualmente attivo e non scaduto (nel caso lo scheduler non sia ancora girato)
        Instant now = Instant.now();
        return rentalRepository.findByUserIdOrderByIdDesc(userId).stream()
                .anyMatch(r -> r.getBook().getId().equals(bookId)
                        && r.getStatus() == RentalStatus.ACTIVE
                        && (r.getDueAt() == null || !r.getDueAt().isBefore(now)));
    }

    private MediaType resolveContentType(Book book, String filePath) {
        try {
            String detectedType = Files.probeContentType(Path.of(filePath));
            if (detectedType != null) {
                return MediaType.parseMediaType(detectedType);
            }
        } catch (Exception ignored) {
            // Fallback in base al formato del libro
        }

        if (book.getFormat() == BookFormat.EBOOK) {
            return MediaType.APPLICATION_PDF;
        }
        if (book.getFormat() == BookFormat.AUDIOBOOK) {
            return MediaType.parseMediaType("audio/mpeg");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}