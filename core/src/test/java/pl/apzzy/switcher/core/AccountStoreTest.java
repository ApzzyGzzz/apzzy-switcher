package pl.apzzy.switcher.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AccountStoreTest {
	@TempDir Path dir;

	private File config() { return dir.resolve("config").toFile(); }
	private Path json() { return dir.resolve("config/apzzy-switcher/accounts.json"); }
	private String text() throws Exception { return new String(Files.readAllBytes(json()), StandardCharsets.UTF_8); }
	private AccountStore open(String keyName) {
		return new AccountStore(config(), new SecretBox(dir.resolve(keyName).resolve("master.key").toFile()));
	}
	private void write(String s) throws Exception {
		Files.createDirectories(json().getParent());
		Files.write(json(), s.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void keepsAccountsAcrossRestartsWithoutPlaintextTokens() throws Exception {
		AccountStore s = open("key");
		s.addOrReplace(TestData.microsoft("Premium", 1));
		s.addOrReplace(Account.offline("Cracked"));

		for (String secret : new String[]{"ACCESS-", "REFRESH-", "XUID-"}) assertFalse(text().contains(secret), secret);

		AccountStore again = open("key");
		assertEquals(Arrays.asList("Premium", "Cracked"), TestData.names(again));
		Account ms = again.all().get(0);
		assertEquals("ACCESS-Premium", ms.accessToken);
		assertEquals("REFRESH-Premium", ms.refreshToken);
		assertEquals("XUID-Premium", ms.xuid);
	}

	@Test
	void encryptsOldPlaintextFileOnLoad() throws Exception {
		write("{\"version\":1,\"accounts\":[{\"type\":\"MICROSOFT\",\"name\":\"Old\",\"uuid\":\"00000000-0000-0000-0000-000000000001\","
				+ "\"accessToken\":\"PLAIN-A\",\"refreshToken\":\"PLAIN-R\",\"xuid\":\"PLAIN-X\",\"expiresAt\":1}]}");
		assertEquals("PLAIN-R", open("key").all().get(0).refreshToken);
		assertFalse(text().contains("PLAIN-"));
		assertEquals("PLAIN-R", open("key").all().get(0).refreshToken);
	}

	@Test
	void replacesTheSameAccountInPlace() {
		AccountStore s = open("key");
		s.addOrReplace(TestData.microsoft("A", 1));
		s.addOrReplace(TestData.microsoft("B", 2));
		s.addOrReplace(TestData.microsoft("A-renamed", 1));
		assertEquals(Arrays.asList("A-renamed", "B"), TestData.names(s));
	}

	@Test
	void movesWithinBounds() {
		AccountStore s = open("key");
		for (String n : new String[]{"A", "B", "C"}) s.addOrReplace(Account.offline(n));
		s.move(s.all().get(2), -1);
		assertEquals(Arrays.asList("A", "C", "B"), TestData.names(s));
		s.move(s.all().get(0), -1);
		assertEquals(Arrays.asList("A", "C", "B"), TestData.names(s));
	}

	@Test
	void accountsFromAnotherComputerNeedLoginButStayListed() {
		open("computer-a").addOrReplace(TestData.microsoft("Premium", 1));
		Account a = open("computer-b").all().get(0);
		assertNull(a.refreshToken);
		assertTrue(a.needsRefresh(), "nie wolno uzyc pustego tokenu jak waznego");
	}

	@Test
	void changesOnAnotherComputerDoNotDestroyTokens() {
		open("computer-a").addOrReplace(TestData.microsoft("Premium", 1));
		open("computer-b").addOrReplace(Account.offline("Cracked"));
		AccountStore back = open("computer-a");
		assertEquals(Arrays.asList("Premium", "Cracked"), TestData.names(back));
		assertEquals("REFRESH-Premium", back.all().get(0).refreshToken);
		assertFalse(back.all().get(0).needsRefresh());
	}

	@Test
	void damagedFileIsBackedUpInsteadOfOverwritten() throws Exception {
		write("{\"version\":2,\"accounts\":[{\"type\":\"OFFL");
		open("key").addOrReplace(Account.offline("New"));
		assertEquals(Arrays.asList("New"), TestData.names(open("key")));
		try (Stream<Path> files = Files.list(json().getParent())) {
			Path backup = files.filter(p -> p.getFileName().toString().contains("broken")).findFirst().orElse(null);
			assertNotNull(backup, "brak kopii uszkodzonego pliku");
			assertTrue(new String(Files.readAllBytes(backup)).contains("OFFL"));
		}
	}

	@Test
	void leavesNoTemporaryFiles() throws Exception {
		AccountStore s = open("key");
		s.addOrReplace(Account.offline("A"));
		s.addOrReplace(Account.offline("B"));
		try (Stream<Path> files = Files.list(json().getParent())) {
			assertEquals(1, files.count());
		}
	}

	@Test
	void oneDamagedEntryDoesNotLoseTheOthers() throws Exception {
		write("{\"version\":2,\"accounts\":[{\"type\":\"OFFLINE\",\"name\":\"A\",\"uuid\":\"00000000-0000-0000-0000-000000000001\"},"
				+ "{\"type\":\"???\"},\"smiec\",{\"type\":\"OFFLINE\",\"name\":\"B\",\"uuid\":\"00000000-0000-0000-0000-000000000002\"}]}");
		assertEquals(Arrays.asList("A", "B"), TestData.names(open("key")));
		assertTrue(Files.exists(json().resolveSibling("accounts.broken.json")));
	}
}
