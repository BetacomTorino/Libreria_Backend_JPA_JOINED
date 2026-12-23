package com.betacom.be.services.implementations;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.services.interfaces.IFileService;

@Service
public class FileImpl implements IFileService {

    @Value("${app.storage.books:uploads/books}")
    private String storagePath;

    @Override
    public String saveFile(MultipartFile file, BookFormat type) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File non valido");
        }

        String folder;

        switch (type) {
            case EBOOK:
                folder = "ebooks";
                break;

            case AUDIOBOOK:
                folder = "audiobooks";
                break;

            default:
                throw new IllegalArgumentException(
                    "I libri fisici non possono avere un file"
                );
        }

        try {
            String originalName = file.getOriginalFilename();

            String extension = "";

            if (originalName != null && originalName.contains(".")) {
                extension = originalName.substring(
                    originalName.lastIndexOf(".")
                ).toLowerCase();
            }

            String fileName = UUID.randomUUID() + extension;

            Path directory = Paths.get(storagePath, folder)
                                  .toAbsolutePath()
                                  .normalize();

            Files.createDirectories(directory);

            Path destination = directory.resolve(fileName)
                                         .normalize();

            if (!destination.startsWith(directory)) {
                throw new SecurityException("Percorso non valido");
            }

            Files.copy(file.getInputStream(), destination);

            return Paths.get(storagePath, folder, fileName)
                        .toString()
                        .replace("\\", "/");

        } catch (IOException e) {
            throw new RuntimeException(
                "Errore durante il salvataggio del file", e
            );
        }
    }

    @Override
    public Resource loadFile(String filePath) {

        if (filePath == null || filePath.isBlank()) {
            throw LibreriaException.notFound("file_not_found");
        }

        try {
            Path root = Paths.get(storagePath)
                             .toAbsolutePath()
                             .normalize();

            Path file = Paths.get(filePath)
                             .toAbsolutePath()
                             .normalize();

            if (!file.startsWith(root)) {
                throw LibreriaException.notFound("file_not_found");
            }

            if (!Files.exists(file) || !Files.isRegularFile(file)) {
                throw LibreriaException.notFound("file_not_found");
            }

            Resource resource = new UrlResource(file.toUri());

            if (resource.exists() && resource.isReadable()) {
                return resource;
            }

            throw LibreriaException.notFound("file_not_found");

        } catch (LibreriaException e) {
            throw e;
        } catch (Exception e) {
            throw LibreriaException.notFound("file_not_found");
        }
    }

    @Override
    public void deleteFile(String filePath) {

        if (filePath == null || filePath.isBlank()) {
            return;
        }

        try {
            Path root = Paths.get(storagePath)
                             .toAbsolutePath()
                             .normalize();

            Path file = Paths.get(filePath)
                             .toAbsolutePath()
                             .normalize();

            if (!file.startsWith(root)) {
                throw new SecurityException("Percorso non autorizzato");
            }

            Files.deleteIfExists(file);

        } catch (IOException e) {
            throw new RuntimeException(
                "Errore durante la cancellazione del file", e
            );
        }
    }
}