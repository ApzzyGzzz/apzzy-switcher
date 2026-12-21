package pl.apzzy.switcher.core;

import java.util.List;
import java.util.stream.Collectors;

final class TestData {
	static Account microsoft(String name, int n) {
		Account a = new Account();
		a.type = Account.Type.MICROSOFT;
		a.name = name;
		a.uuid = String.format("00000000-0000-0000-0000-%012d", n);
		a.accessToken = "ACCESS-" + name;
		a.refreshToken = "REFRESH-" + name;
		a.xuid = "XUID-" + name;
		a.expiresAt = System.currentTimeMillis() + 3_600_000L;
		return a;
	}

	static List<String> names(AccountStore store) {
		return store.all().stream().map(a -> a.name).collect(Collectors.toList());
	}

	private TestData() {}
}
