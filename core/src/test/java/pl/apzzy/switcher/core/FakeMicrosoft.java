package pl.apzzy.switcher.core;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Udaje serwery Microsoft, Xbox i Minecraft. Odpowiedzi na /token bierze po kolei z kolejki. */
final class FakeMicrosoft implements Http.Transport {
	static final String TOKENS = "{\"access_token\":\"msa\",\"refresh_token\":\"NEW-REFRESH\"}";
	static final Object OFFLINE = new Object();

	final Deque<Object> tokenAnswers = new ArrayDeque<>();
	final List<String> urls = new ArrayList<>();
	int profileCode = 200;
	Runnable beforeProfile = () -> {};

	FakeMicrosoft answer(int code, String body) {
		tokenAnswers.add(new Http.Response(code, body));
		return this;
	}

	FakeMicrosoft goOffline() {
		tokenAnswers.add(OFFLINE);
		return this;
	}

	@Override
	public Http.Response request(String method, String url, String contentType, String body, String bearer) throws IOException {
		urls.add(url);
		if (url.contains("oauth20_connect")) {
			return new Http.Response(200, "{\"user_code\":\"ABCD1234\",\"device_code\":\"dev\",\"verification_uri\":\"https://www.microsoft.com/link\",\"interval\":1,\"expires_in\":60}");
		}
		if (url.contains("oauth20_token")) {
			Object next = tokenAnswers.poll();
			if (next == null) throw new AssertionError("nieoczekiwane zapytanie o token");
			if (next == OFFLINE) throw new IOException("Connection reset");
			return (Http.Response) next;
		}
		if (url.contains("user.auth.xboxlive.com")) return new Http.Response(200, "{\"Token\":\"xbl\"}");
		if (url.contains("xsts.auth.xboxlive.com")) {
			return new Http.Response(200, "{\"Token\":\"xsts\",\"DisplayClaims\":{\"xui\":[{\"uhs\":\"hash\",\"xid\":\"2535\"}]}}");
		}
		if (url.contains("login_with_xbox")) return new Http.Response(200, "{\"access_token\":\"mc-token\",\"expires_in\":86400}");
		if (url.contains("minecraft/profile")) {
			beforeProfile.run();
			return new Http.Response(profileCode, "{\"id\":\"00000000000000000000000000000001\",\"name\":\"Premium\"}");
		}
		throw new AssertionError("nieznany adres " + url);
	}
}
