package pl.apzzy.switcher.core;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
		if (keyFile.isFile()) {
			byte[] k = Base64.getDecoder().decode(new String(Files.readAllBytes(keyFile.toPath()), StandardCharsets.US_ASCII).trim());
			if (k.length == 32) return key = k;
		}
		if (!create) return null;
		byte[] k = new byte[32];
		RNG.nextBytes(k);
		File dir = keyFile.getParentFile();
		dir.mkdirs();
		Files.write(keyFile.toPath(), Base64.getEncoder().encode(k));
		restrict(dir, true);
		restrict(keyFile, false);
		return key = k;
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
