package com.betacom.be.controllers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.models.Book;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.services.interfaces.IFileService;

import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final IFileService fileService;
    private final IBookRepository bookRepository;

    @GetMapping("/{bookId}")
    public ResponseEntity<Resource> getFile(
            @PathVariable Long bookId) {

        Book book = bookRepository.findById(bookId)
            .orElseThrow(() ->
                new RuntimeException("Libro non trovato")
            );

        String filePath = book.getFilePath();

        if (filePath == null || filePath.isBlank()) {
            throw new RuntimeException(
                "Il libro non possiede un file digitale"
            );
        }

        Resource resource = fileService.loadFile(filePath);

        MediaType contentType = MediaType.APPLICATION_OCTET_STREAM;

        try {
            String detectedType = Files.probeContentType(
                Path.of(filePath)
            );

            if (detectedType != null) {
                contentType = MediaType.parseMediaType(detectedType);
            }

        } catch (IOException ignored) {
            // Mantiene application/octet-stream
        }

        return ResponseEntity.ok()
            .contentType(contentType)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "inline; filename=\"" + resource.getFilename() + "\""
            )
            .body(resource);
    }
}