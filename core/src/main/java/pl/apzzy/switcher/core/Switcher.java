package pl.apzzy.switcher.core;

import java.io.File;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Wspolna logika: wybor konta, odswiezanie tokenu w tle i przekazanie sesji
 * do warstwy danej wersji MC (SessionApplier), bez restartu gry.
 */
public final class Switcher {
	/** Implementowane osobno dla kazdej wersji Minecrafta. */
	public interface SessionApplier {
		/** Wywolywane na watku gry. */
		void apply(String name, UUID uuid, String accessToken, String xuid, boolean microsoft);
		/** Uruchamia zadanie na watku gry (np. Minecraft.execute). */
		void runOnMain(Runnable r);
	}

	public interface Callback {
		void done(Account acc, String error);
	}

	private static AccountStore store;
	private static SessionApplier applier;
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "apzzy-switcher-auth");
		t.setDaemon(true);
		return t;
	});

	public static void init(File configDir, SessionApplier sessionApplier) {
		init(new AccountStore(configDir), sessionApplier);
	}

	static void init(AccountStore accountStore, SessionApplier sessionApplier) {
		store = accountStore;
		applier = sessionApplier;
	}

	public static AccountStore store() { return store; }

	public static void async(Runnable r) { IO.execute(r); }

	/** Loguje na wybrane konto. Konta MS sa najpierw odswiezane w tle. */
	public static void login(final Account acc, final Callback cb) {
		if (!acc.isMicrosoft()) {
			applier.apply(acc.name, acc.uuid(), "0", null, false);
			cb.done(acc, null);
			return;
		}
		IO.execute(() -> {
			try {
				Account fresh = acc.needsRefresh() ? MicrosoftAuth.refresh(acc) : acc;
				if (fresh != acc) store.addOrReplace(fresh); // podmienia w miejscu, wiec kolejnosc listy zostaje
				final Account f = fresh;
				applier.runOnMain(() -> {
					applier.apply(f.name, f.uuid(), f.accessToken, f.xuid, true);
					cb.done(f, null);
				});
			} catch (final Exception e) {
				applier.runOnMain(() -> cb.done(acc, e.getMessage() == null ? e.toString() : e.getMessage()));
			}
		});
	}

	private Switcher() {}
}
