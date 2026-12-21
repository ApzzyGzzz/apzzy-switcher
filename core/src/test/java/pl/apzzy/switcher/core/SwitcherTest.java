package pl.apzzy.switcher.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SwitcherTest {
	@TempDir Path dir;
	private final FakeMicrosoft ms = new FakeMicrosoft();
	private final List<String> applied = new ArrayList<>();
	private AccountStore store;

	@BeforeEach
	void start() {
		Http.transport = ms;
		store = new AccountStore(dir.toFile(), new SecretBox(dir.resolve("key/master.key").toFile()));
		Switcher.init(store, new Switcher.SessionApplier() {
			@Override public void apply(String name, UUID uuid, String token, String xuid, boolean microsoft) {
				applied.add(name + ":" + token);
			}
			@Override public void runOnMain(Runnable r) { r.run(); }
		});
	}

	@AfterEach void restore() { Http.transport = Http.NETWORK; }

	private String login(Account a) throws Exception {
		CompletableFuture<String> done = new CompletableFuture<>();
		Switcher.login(a, (acc, err) -> done.complete(err == null ? "" : err));
		return done.get(10, TimeUnit.SECONDS);
	}

	@Test
	void refreshingAnAccountKeepsItsPlaceOnTheList() throws Exception {
		Account expired = TestData.microsoft("Premium", 1);
		expired.expiresAt = 0;
		store.addOrReplace(expired);
		store.addOrReplace(Account.offline("Cracked"));
		ms.answer(200, FakeMicrosoft.TOKENS);

		assertEquals("", login(expired));
		assertEquals(Arrays.asList("Premium:mc-token"), applied);
		assertEquals(Arrays.asList("Premium", "Cracked"), TestData.names(store));
		assertEquals("NEW-REFRESH", store.all().get(0).refreshToken);
	}

	@Test
	void validTokenIsUsedWithoutContactingMicrosoft() throws Exception {
		assertEquals("", login(TestData.microsoft("Premium", 1)));
		assertEquals(Arrays.asList("Premium:ACCESS-Premium"), applied);
		assertTrue(ms.urls.isEmpty());
	}

	@Test
	void failedRefreshLeavesSessionAndListAlone() throws Exception {
		Account expired = TestData.microsoft("Premium", 1);
		expired.expiresAt = 0;
		store.addOrReplace(expired);
		ms.goOffline();
		assertEquals("Connection reset", login(expired));
		assertTrue(applied.isEmpty());
		assertEquals("REFRESH-Premium", store.all().get(0).refreshToken);
	}
}
