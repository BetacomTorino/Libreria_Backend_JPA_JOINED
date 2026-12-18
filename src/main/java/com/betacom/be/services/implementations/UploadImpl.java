
package com.betacom.be.services.implementations;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.betacom.be.services.interfaces.IUploadServices;
import com.betacom.be.exceptions.LibreriaException;;

@Service
public class UploadImpl implements IUploadServices{

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 25_000_000L;

    private final Path coversDirectory;

    public UploadImpl(
            @Value("${app.upload.dir:uploads}") String uploadDir) {

        this.coversDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize()
                .resolve("covers")
                .normalize();
    }

    /**
     * Salva una nuova copertina.
     * Restituisce il percorso relativo da memorizzare nel database.
     */
    public String saveCover(MultipartFile file) {

        String extension = validateFile(file);

        try {
            Files.createDirectories(coversDirectory);

            String filename = UUID.randomUUID() + "." + extension;

            Path destination = coversDirectory.resolve(filename);

            try (var inputStream = file.getInputStream()) {
                Files.copy(inputStream, destination);
            }

            return "covers/" + filename;

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Errore durante il salvataggio della copertina", e);
        }
    }

    /**
     * Recupera una copertina dal filesystem.
     * Riceve il percorso relativo memorizzato nel database.
     */
    public Resource getCover(String coverPath) {

        Path filePath;
        try {
            filePath = resolveCoverPath(coverPath);
        } catch (IllegalArgumentException e) {
            throw LibreriaException.notFound("cover_not_found");
        }

        if (!Files.isRegularFile(filePath) ||
                !Files.isReadable(filePath)) {

            throw LibreriaException.notFound("cover_not_found");
        }

        return new FileSystemResource(filePath);
    }

    /**
     * Elimina una copertina dal filesystem.
     */
    public void deleteCover(String coverPath) {

        Path filePath = resolveCoverPath(coverPath);

        try {
            Files.deleteIfExists(filePath);

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Errore durante l'eliminazione della copertina", e);
        }
    }

    /**
     * Valida il file e restituisce la sua estensione effettiva.
     */
    private String validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Nessuna immagine selezionata");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Dimensione massima consentita: 5 MB");
        }

        try (ImageInputStream input =
                ImageIO.createImageInputStream(file.getInputStream())) {

            if (input == null) {
                throw new IllegalArgumentException(
                        "File immagine non valido");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                        "Formato immagine non supportato");
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(input);

                String format = reader.getFormatName().toLowerCase();

                if (!format.equals("jpeg") &&
                        !format.equals("jpg") &&
                        !format.equals("png")) {

                    throw new IllegalArgumentException(
                            "Sono consentite soltanto immagini JPEG e PNG");
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0 ||
                        (long) width * height > MAX_IMAGE_PIXELS) {

                    throw new IllegalArgumentException(
                            "Dimensioni dell'immagine non consentite");
                }

                if (reader.read(0) == null) {
                    throw new IllegalArgumentException(
                            "Immagine non valida");
                }

                return format.equals("png") ? "png" : "jpg";

            } finally {
                reader.dispose();
            }

        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Impossibile leggere il file immagine", e);
        }
    }

    /**
     * Verifica che il percorso appartenga alla cartella covers.
     */
    private Path resolveCoverPath(String coverPath) {

        if (coverPath == null || coverPath.isBlank()) {
            throw new IllegalArgumentException(
                    "Percorso copertina non valido");
        }

        Path relativePath = Paths.get(coverPath).normalize();

        if (relativePath.isAbsolute() ||
                relativePath.getNameCount() != 2 ||
                !relativePath.getName(0).toString().equals("covers")) {

            throw new IllegalArgumentException(
                    "Percorso non autorizzato");
        }

        Path filePath = coversDirectory
                .resolve(relativePath.getFileName())
                .normalize();

        if (!filePath.startsWith(coversDirectory) ||
                filePath.equals(coversDirectory)) {

            throw new IllegalArgumentException(
                    "Percorso non autorizzato");
        }

        return filePath;
    }
}
