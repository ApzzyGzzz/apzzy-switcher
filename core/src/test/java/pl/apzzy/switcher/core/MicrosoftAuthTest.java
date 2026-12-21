package pl.apzzy.switcher.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MicrosoftAuthTest {
	private static final String PENDING = "{\"error\":\"authorization_pending\"}";
	private final FakeMicrosoft ms = new FakeMicrosoft();

	@BeforeEach void fake() { Http.transport = ms; }
	@AfterEach void restore() { Http.transport = Http.NETWORK; }

	private Account login() throws Exception {
		return MicrosoftAuth.pollAndLogin(MicrosoftAuth.requestDeviceCode(), () -> false);
	}

	private String error(org.junit.jupiter.api.function.Executable e) {
		return assertThrows(MicrosoftAuth.AuthException.class, e).getMessage();
	}

	@Test
	void logsInOnceTheCodeIsEntered() throws Exception {
		ms.answer(400, PENDING).answer(200, FakeMicrosoft.TOKENS);
		Account a = login();
		assertEquals("Premium", a.name);
		assertEquals("00000000-0000-0000-0000-000000000001", a.uuid);
		assertEquals("mc-token", a.accessToken);
		assertEquals("NEW-REFRESH", a.refreshToken);
		assertEquals("2535", a.xuid);
		assertFalse(a.needsRefresh());
	}

	@Test
	void shortNetworkOutageDoesNotCancelLogin() throws Exception {
		ms.answer(400, PENDING).goOffline().goOffline().answer(200, FakeMicrosoft.TOKENS);
		assertEquals("Premium", login().name);
	}

	@Test
	void declinedAndExpiredCodesAreReported() {
		ms.answer(400, "{\"error\":\"authorization_declined\"}");
		assertEquals("apzzy.err.declined", error(this::login));
		ms.answer(400, "{\"error\":\"expired_token\"}");
		assertEquals("apzzy.err.code_expired", error(this::login));
	}

	@Test
	void cancellingDuringTheLastStepsAddsNoAccount() throws Exception {
		AtomicBoolean cancelled = new AtomicBoolean();
		ms.answer(200, FakeMicrosoft.TOKENS);
		ms.beforeProfile = () -> cancelled.set(true);
		MicrosoftAuth.DeviceCode code = MicrosoftAuth.requestDeviceCode();
		assertThrows(InterruptedException.class, () -> MicrosoftAuth.pollAndLogin(code, cancelled::get));
	}

	@Test
	void accountWithoutTheGameIsReported() {
		ms.answer(200, FakeMicrosoft.TOKENS);
		ms.profileCode = 404;
		assertEquals("apzzy.err.no_java", error(this::login));
	}

	@Test
	void refreshKeepsOldRefreshTokenWhenNoneIsSent() throws Exception {
		ms.answer(200, "{\"access_token\":\"msa\"}");
		assertEquals("REFRESH-Premium", MicrosoftAuth.refresh(TestData.microsoft("Premium", 1)).refreshToken);
	}

	@Test
	void onlyRejectedTokensMeanTheSessionExpired() {
		Account a = TestData.microsoft("Premium", 1);
		ms.answer(400, "{\"error\":\"invalid_grant\"}");
		assertEquals("apzzy.err.session_expired", Msg.split(error(() -> MicrosoftAuth.refresh(a)))[0]);
		ms.answer(503, "Service Unavailable");
		assertEquals("apzzy.err.http", Msg.split(error(() -> MicrosoftAuth.refresh(a)))[0], "awaria serwera to nie wygasla sesja");
	}
}
