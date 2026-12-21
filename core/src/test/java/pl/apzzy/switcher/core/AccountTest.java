package pl.apzzy.switcher.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AccountTest {
	@Test
	void offlineUuidMatchesVanillaServers() {
		// UUID, ktory serwer w trybie offline nadaje graczowi "Notch"
		assertEquals("b50ad385-829d-3141-a216-7e7d7539ba7f", Account.offlineUuid("Notch").toString());
	}

	@Test
	void validatesNicknames() {
		assertTrue(Account.isValidName("a"));
		assertTrue(Account.isValidName("Apzzy_Test_12345"));
		assertFalse(Account.isValidName(null));
		assertFalse(Account.isValidName(""));
		assertFalse(Account.isValidName("has space"));
		assertFalse(Account.isValidName("ApzzyTest1234567x"), "17 znakow");
		assertFalse(Account.isValidName("zażółć"));
	}

	@Test
	void onlyMicrosoftAccountsNeedRefresh() {
		assertFalse(Account.offline("Nick").needsRefresh());
		Account ms = TestData.microsoft("Premium", 1);
		assertFalse(ms.needsRefresh());
		ms.expiresAt = System.currentTimeMillis() + 30_000L;
		assertTrue(ms.needsRefresh(), "minute przed wygasnieciem juz odswiezamy");
	}
}
