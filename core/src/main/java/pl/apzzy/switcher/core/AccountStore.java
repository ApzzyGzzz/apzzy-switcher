package pl.apzzy.switcher.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Lista kont w config/apzzy-switcher/accounts.json (wspolna dla wszystkich wersji MC).
 * Tokeny Microsoft (access, refresh) i XUID sa zapisywane wylacznie zaszyfrowane (pole "secret"),
 * klucz lezy poza folderem gry - patrz {@link SecretBox}.
 */
public final class AccountStore {
	private static final int FORMAT = 2;

	private final File file;
	private final SecretBox box;
	private final List<Account> accounts = new ArrayList<Account>();

	public AccountStore(File configDir) {
		this(configDir, new SecretBox());
	}

	AccountStore(File configDir, SecretBox box) {
		File dir = new File(configDir, "apzzy-switcher");
		dir.mkdirs();
		this.file = new File(dir, "accounts.json");
		this.box = box;
		load();
	}

	public synchronized List<Account> all() { return new ArrayList<Account>(accounts); }

	public synchronized void addOrReplace(Account a) {
		for (int i = 0; i < accounts.size(); i++) {
			Account o = accounts.get(i);
			if (o.type == a.type && o.uuid.equalsIgnoreCase(a.uuid)) {
				accounts.set(i, a);
				save();
				return;
			}
		}
		accounts.add(a);
		save();
	}

	public synchronized void remove(Account a) {
		accounts.remove(a);
		save();
	}

	public synchronized void move(Account a, int delta) {
		int i = accounts.indexOf(a), j = i + delta;
		if (i < 0 || j < 0 || j >= accounts.size()) return;
		accounts.set(i, accounts.get(j));
		accounts.set(j, a);
		save();
	}

	private void load() {
		accounts.clear();
		if (!file.isFile()) return;
		boolean hadPlaintext = false;
		try {
			JsonObject root = Json.parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
			if (root == null || !root.has("accounts")) return;
			for (JsonElement e : root.getAsJsonArray("accounts")) {
				if (!e.isJsonObject()) continue;
				JsonObject o = e.getAsJsonObject();
				Account a = new Account();
				try {
					a.type = Account.Type.valueOf(Json.str(o, "type"));
				} catch (Exception ex) {
					continue;
				}
				a.name = Json.str(o, "name");
				a.uuid = Json.str(o, "uuid");
				if (a.name == null || a.uuid == null) continue;
				a.expiresAt = o.has("expiresAt") ? o.get("expiresAt").getAsLong() : 0L;
				if (a.type == Account.Type.OFFLINE) {
					a.accessToken = "0";
				} else if (o.has("secret")) {
					JsonObject s = Json.parse(box.open(Json.str(o, "secret")));
					if (s != null) {
						a.accessToken = Json.str(s, "a");
						a.refreshToken = Json.str(s, "r");
						a.xuid = Json.str(s, "x");
					} else {
						a.expiresAt = 0L; // nie da sie odszyfrowac: trzeba zalogowac sie ponownie
					}
				} else {
					// stary format (v1) z jawnymi tokenami - wczytaj i od razu zapisz zaszyfrowane
					a.accessToken = Json.str(o, "accessToken");
					a.refreshToken = Json.str(o, "refreshToken");
					a.xuid = Json.str(o, "xuid");
					hadPlaintext = true;
				}
				accounts.add(a);
			}
		} catch (Exception e) {
			System.err.println("[apzzy-switcher] Nie mozna wczytac listy kont: " + e.getClass().getSimpleName());
		}
		if (hadPlaintext) save();
	}

	public synchronized void save() {
		JsonObject root = new JsonObject();
		root.addProperty("version", FORMAT);
		JsonArray arr = new JsonArray();
		for (Account a : accounts) {
			JsonObject o = new JsonObject();
			o.addProperty("type", a.type.name());
			o.addProperty("name", a.name);
			o.addProperty("uuid", a.uuid);
			if (a.isMicrosoft()) {
				o.addProperty("expiresAt", a.expiresAt);
				JsonObject s = new JsonObject();
				s.addProperty("a", a.accessToken);
				s.addProperty("r", a.refreshToken);
				s.addProperty("x", a.xuid);
				try {
					o.addProperty("secret", box.seal(s.toString()));
				} catch (Exception e) {
					// bez szyfrowania NIE zapisujemy tokenow - konto zostanie, ale trzeba bedzie sie zalogowac ponownie
					System.err.println("[apzzy-switcher] Szyfrowanie niedostepne, tokeny nie zostana zapisane: " + e.getClass().getSimpleName());
				}
			}
			arr.add(o);
		}
		root.add("accounts", arr);
		try {
			File tmp = new File(file.getPath() + ".tmp");
			Files.write(tmp.toPath(), Json.GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
			if (file.exists() && !file.delete()) throw new IOException("delete failed");
			if (!tmp.renameTo(file)) throw new IOException("rename failed");
		} catch (IOException e) {
			System.err.println("[apzzy-switcher] Nie mozna zapisac listy kont: " + e.getMessage());
		}
	}
}
