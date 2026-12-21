package pl.apzzy.switcher.core;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Konto zapisane w switcherze. Java 8, bez zaleznosci od Minecrafta. */
public final class Account {
	public enum Type { OFFLINE, MICROSOFT }

	public Type type;
	public String name;
	public String uuid;           // z myslnikami
	public String accessToken;    // token Minecrafta (MS) albo "0" (offline)
	public String refreshToken;   // token odswiezania Microsoft (tylko MS)
	public String xuid;           // Xbox user id (tylko MS)
	public long expiresAt;        // ms epoch, kiedy wygasa accessToken
	/** Zaszyfrowane tokeny, ktorych nie da sie tu odczytac (klucz z innego komputera). Zapisywane z powrotem bez zmian. */
	String sealed;

	public Account() {}

	public static Account offline(String name) {
		Account a = new Account();
		a.type = Type.OFFLINE;
		a.name = name;
		a.uuid = offlineUuid(name).toString();
		a.accessToken = "0";
		return a;
	}

	/** Ten sam UUID co serwery w trybie offline (OfflinePlayer:nick). */
	public static UUID offlineUuid(String name) {
		return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
	}

	public UUID uuid() { return UUID.fromString(uuid); }

	public boolean isMicrosoft() { return type == Type.MICROSOFT; }

	public boolean needsRefresh() {
		return isMicrosoft() && (accessToken == null || System.currentTimeMillis() > expiresAt - 60000L);
	}

	/** Prawidlowy nick Minecrafta: 1-16 znakow, litery/cyfry/podkreslnik. */
	public static boolean isValidName(String name) {
		return name != null && name.matches("[A-Za-z0-9_]{1,16}");
	}
}
