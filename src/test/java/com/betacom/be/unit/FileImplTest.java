package com.betacom.be.unit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.betacom.be.enums.BookFormat;
import com.betacom.be.exceptions.LibreriaException;
import com.betacom.be.services.implementations.FileImpl;

/** Unit test di FileImpl (salvataggio/lettura/cancellazione dei file ebook/audiobook). */
class FileImplTest {

	@TempDir Path tmp;
	private FileImpl impl;

	@BeforeEach
	void setUp() {
		impl = new FileImpl();
		ReflectionTestUtils.setField(impl, "storagePath", tmp.toString());
	}

	private MultipartFile pdf() {
		return new MockMultipartFile("file", "libro.pdf", "application/pdf", "contenuto".getBytes());
	}

	/* ---------- saveFile ---------- */

	@Test
	void saveFile_null_throws() {
		assertThrows(IllegalArgumentException.class, () -> impl.saveFile(null, BookFormat.EBOOK));
	}

	@Test
	void saveFile_empty_throws() {
		MultipartFile empty = new MockMultipartFile("file", "x.pdf", "application/pdf", new byte[0]);
		assertThrows(IllegalArgumentException.class, () -> impl.saveFile(empty, BookFormat.EBOOK));
	}

	@Test
	void saveFile_physical_throws() {
		assertThrows(IllegalArgumentException.class, () -> impl.saveFile(pdf(), BookFormat.PHYSICAL));
	}

	@Test
	void saveFile_ebook_success() {
		String path = impl.saveFile(pdf(), BookFormat.EBOOK);
		assertTrue(path.contains("ebooks"));
		assertTrue(path.endsWith(".pdf"));
		assertTrue(Files.isRegularFile(Paths.get(path)));
	}

	@Test
	void saveFile_audiobook_success() {
		MultipartFile mp3 = new MockMultipartFile("file", "track.mp3", "audio/mpeg", "audio".getBytes());
		String path = impl.saveFile(mp3, BookFormat.AUDIOBOOK);
		assertTrue(path.contains("audiobooks"));
		assertTrue(path.endsWith(".mp3"));
	}

	/* ---------- loadFile ---------- */

	@Test
	void loadFile_success() {
		String path = impl.saveFile(pdf(), BookFormat.EBOOK);
		Resource res = impl.loadFile(path);
		assertTrue(res.exists());
	}

	@Test
	void loadFile_notFound_throws() {
		String missing = tmp.resolve("ebooks/inesistente.pdf").toString();
		LibreriaException ex = assertThrows(LibreriaException.class, () -> impl.loadFile(missing));
		assertEquals("file_not_found", ex.getCode());
	}

	@Test
	void loadFile_outsideRoot_throws() {
		LibreriaException ex = assertThrows(LibreriaException.class, () -> impl.loadFile("/etc/hosts"));
		assertEquals("file_not_found", ex.getCode());
	}

	/* ---------- deleteFile ---------- */

	@Test
	void deleteFile_null_noOp() {
		assertDoesNotThrow(() -> impl.deleteFile(null));
		assertDoesNotThrow(() -> impl.deleteFile("  "));
	}

	@Test
	void deleteFile_success() {
		String path = impl.saveFile(pdf(), BookFormat.EBOOK);
		assertTrue(Files.exists(Paths.get(path)));
		impl.deleteFile(path);
		assertTrue(!Files.exists(Paths.get(path)));
	}

	@Test
	void deleteFile_outsideRoot_throws() {
		assertThrows(SecurityException.class, () -> impl.deleteFile("/etc/hosts"));
	}
}