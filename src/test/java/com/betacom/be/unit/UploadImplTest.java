package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.services.implementations.UploadImpl;

/** Unit test di UploadImpl (gestione copertine). Usa una cartella temporanea e immagini generate al volo. */
class UploadImplTest {

	@TempDir Path tmp;
	private UploadImpl impl;

	@BeforeEach
	void setUp() {
		impl = new UploadImpl(tmp.toString());
	}

	private byte[] image(String fmt, int w, int h) throws IOException {
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		ImageIO.write(img, fmt, bos);
		return bos.toByteArray();
	}

	private MockMultipartFile file(String name, String contentType, byte[] bytes) {
		return new MockMultipartFile("file", name, contentType, bytes);
	}

	/* ---------- saveCover ---------- */

	@Test
	void saveCover_png_success() throws IOException {
		String path = impl.saveCover(file("c.png", "image/png", image("png", 50, 50)));
		assertTrue(path.startsWith("covers/"));
		assertTrue(path.endsWith(".png"));
		assertTrue(Files.isRegularFile(tmp.resolve(path)));
	}

	@Test
	void saveCover_jpg_success() throws IOException {
		String path = impl.saveCover(file("c.jpg", "image/jpeg", image("jpeg", 40, 40)));
		assertTrue(path.endsWith(".jpg"));
		assertTrue(Files.isRegularFile(tmp.resolve(path)));
	}

	@Test
	void saveCover_empty_throws() {
		assertThrows(IllegalArgumentException.class,
				() -> impl.saveCover(file("c.png", "image/png", new byte[0])));
	}

	@Test
	void saveCover_notAnImage_throws() {
		assertThrows(IllegalArgumentException.class,
				() -> impl.saveCover(file("c.png", "image/png", "non sono un'immagine".getBytes())));
	}

	@Test
	void saveCover_unsupportedFormat_gif_throws() throws IOException {
		assertThrows(IllegalArgumentException.class,
				() -> impl.saveCover(file("c.gif", "image/gif", image("gif", 30, 30))));
	}

	/* ---------- getCover ---------- */

	@Test
	void getCover_success() throws IOException {
		String path = impl.saveCover(file("c.png", "image/png", image("png", 20, 20)));
		Resource res = impl.getCover(path);
		assertTrue(res.exists());
	}

	@Test
	void getCover_notFound_throws() {
		// RF: copertina mancante -> 404 cover_not_found
		LibreriaException ex = assertThrows(LibreriaException.class, () -> impl.getCover("covers/inesistente.png"));
		assertEquals("cover_not_found", ex.getCode());
	}

	@Test
	void getCover_nullPath_throws() {
		assertThrows(LibreriaException.class, () -> impl.getCover("  "));
	}

	@Test
	void getCover_unauthorizedPath_throws() {
		// percorso non dentro "covers/<file>" -> rifiutato (404, non si rivela nulla)
		assertThrows(LibreriaException.class, () -> impl.getCover("etc/passwd"));
		assertThrows(LibreriaException.class, () -> impl.getCover("covers/sub/dir/file.png"));
	}

	/* ---------- deleteCover ---------- */

	@Test
	void deleteCover_success() throws IOException {
		String path = impl.saveCover(file("c.png", "image/png", image("png", 20, 20)));
		assertTrue(Files.isRegularFile(tmp.resolve(path)));
		impl.deleteCover(path);
		assertTrue(!Files.exists(tmp.resolve(path)));
	}

	@Test
	void deleteCover_nonExistent_noError() {
		assertDoesNotThrow(() -> impl.deleteCover("covers/inesistente.png"));
	}
}
