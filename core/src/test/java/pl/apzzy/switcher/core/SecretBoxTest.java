package pl.apzzy.switcher.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SecretBoxTest {
	@TempDir Path dir;

	private File key(String name) { return dir.resolve(name).resolve("master.key").toFile(); }

	@Test
	void opensWhatItSealedAlsoAfterRestart() throws Exception {
		String sealed = new SecretBox(key("a")).seal("tajne żółć");
		assertFalse(sealed.contains("tajne"));
		assertEquals("tajne żółć", new SecretBox(key("a")).open(sealed));
	}

	@Test
	void sameTextIsSealedDifferentlyEachTime() throws Exception {
		SecretBox box = new SecretBox(key("a"));
		assertNotEquals(box.seal("x"), box.seal("x"), "IV musi byc losowy");
	}

	@Test
	void rejectsForeignKeyTamperingAndGarbage() throws Exception {
		SecretBox box = new SecretBox(key("a"));
		String sealed = box.seal("tajne");
		SecretBox other = new SecretBox(key("b"));
		other.seal("cokolwiek");
		assertNull(other.open(sealed), "inny klucz");
		char[] c = sealed.toCharArray();
		c[20] = c[20] == 'A' ? 'B' : 'A';
		assertNull(box.open(new String(c)), "zmieniony szyfrogram");
		assertNull(box.open("to nie base64!"));
		assertNull(box.open(null));
	}

	@Test
	void openingNeverCreatesAKey() {
		assertNull(new SecretBox(key("a")).open("AAAA"));
		assertFalse(key("a").exists());
	}

	@Test
	void damagedKeyFileDoesNotBlockSavingForever() throws Exception {
		Files.createDirectories(key("a").toPath().getParent());
		Files.write(key("a").toPath(), "%%% uszkodzony %%%".getBytes());
		String sealed = new SecretBox(key("a")).seal("tajne");
		assertEquals("tajne", new SecretBox(key("a")).open(sealed));
	}
}
