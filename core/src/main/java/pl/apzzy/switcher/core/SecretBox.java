package pl.apzzy.switcher.core;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumSet;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Szyfruje tokeny kont (AES-256-GCM). Klucz lezy POZA folderem gry
 * (~/.apzzy-switcher/master.key), wiec wyslanie komus folderu .minecraft,
 * configu albo zrzutu plikow nie zdradza zadnej sesji.
 */
final class SecretBox {
	private static final int IV_LEN = 12, TAG_BITS = 128;
	private static final SecureRandom RNG = new SecureRandom();
	private final File keyFile;
	private byte[] key;

	SecretBox() {
		this(new File(new File(System.getProperty("user.home")), ".apzzy-switcher" + File.separator + "master.key"));
	}

	SecretBox(File keyFile) {
		this.keyFile = keyFile;
	}

	/** Klucz tworzony przy pierwszym uzyciu. */
	private synchronized byte[] key(boolean create) throws Exception {
		if (key != null) return key;
		byte[] k = readKey();
		if (k != null || !create) return key = k;

		File dir = keyFile.getParentFile();
		dir.mkdirs();
		restrict(dir, true);
		if (keyFile.exists()) {
			// uszkodzony klucz: odkladamy go na bok, inaczej tokenow nie daloby sie juz nigdy zapisac
			Files.move(keyFile.toPath(), new File(dir, keyFile.getName() + ".broken").toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
		k = new byte[32];
		RNG.nextBytes(k);
		// najpierw caly plik pod inna nazwa, wiec nikt nie zobaczy klucza zapisanego do polowy
		File tmp = File.createTempFile(keyFile.getName(), ".tmp", dir);
		try {
			restrict(tmp, false);
			Files.write(tmp.toPath(), Base64.getEncoder().encode(k));
			Files.move(tmp.toPath(), keyFile.toPath());
		} catch (FileAlreadyExistsException e) {
			k = readKey(); // druga gra uruchomiona w tej samej chwili byla szybsza - uzywamy jej klucza
			if (k == null) throw e;
		} finally {
			Files.deleteIfExists(tmp.toPath());
		}
		return key = k;
	}

	/** null, gdy klucza nie ma albo jest uszkodzony. */
	private byte[] readKey() throws IOException {
		if (!keyFile.isFile()) return null;
		try {
			byte[] k = Base64.getDecoder().decode(new String(Files.readAllBytes(keyFile.toPath()), StandardCharsets.US_ASCII).trim());
			return k.length == 32 ? k : null;
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** Tylko wlasciciel moze czytac klucz (POSIX: 600/700; Windows: profil uzytkownika i tak jest prywatny). */
	private static void restrict(File f, boolean dir) {
		try {
			Files.setPosixFilePermissions(f.toPath(), dir
					? EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE)
					: EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
		} catch (Exception ignored) {
			f.setReadable(false, false);
			f.setReadable(true, true);
			f.setWritable(false, false);
			f.setWritable(true, true);
		}
	}

	String seal(String plain) throws Exception {
		byte[] iv = new byte[IV_LEN];
		RNG.nextBytes(iv);
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key(true), "AES"), new GCMParameterSpec(TAG_BITS, iv));
		byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
		byte[] out = new byte[IV_LEN + ct.length];
		System.arraycopy(iv, 0, out, 0, IV_LEN);
		System.arraycopy(ct, 0, out, IV_LEN, ct.length);
		return Base64.getEncoder().encodeToString(out);
	}

	/** null, gdy nie da sie odszyfrowac (inny komputer / brak klucza / uszkodzone dane). */
	String open(String sealed) {
		try {
			byte[] k = key(false);
			if (k == null || sealed == null) return null;
			byte[] in = Base64.getDecoder().decode(sealed);
			Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
			c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(k, "AES"), new GCMParameterSpec(TAG_BITS, in, 0, IV_LEN));
			return new String(c.doFinal(in, IV_LEN, in.length - IV_LEN), StandardCharsets.UTF_8);
		} catch (Exception e) {
			return null;
		}
	}
}
