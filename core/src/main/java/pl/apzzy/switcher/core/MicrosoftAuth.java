package pl.apzzy.switcher.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * Logowanie Microsoft -> Xbox Live -> XSTS -> Minecraft przez "device code":
 * gracz wpisuje kod na microsoft.com/link, haslo nigdy nie trafia do moda.
 */
public final class MicrosoftAuth {
	/** Publiczny client id launchera Minecraft (konta Live). */
	private static final String CLIENT_ID = "00000000402b5328";
	private static final String SCOPE = "service::user.auth.xboxlive.com::MBI_SSL";
	private static final String DEVICE_URL = "https://login.live.com/oauth20_connect.srf";
	private static final String TOKEN_URL = "https://login.live.com/oauth20_token.srf";

	public static final class DeviceCode {
		public final String userCode, verificationUri, deviceCode;
		public final int intervalSec, expiresInSec;
		DeviceCode(String userCode, String verificationUri, String deviceCode, int intervalSec, int expiresInSec) {
			this.userCode = userCode; this.verificationUri = verificationUri; this.deviceCode = deviceCode;
			this.intervalSec = intervalSec; this.expiresInSec = expiresInSec;
		}
	}

	public static final class AuthException extends Exception {
		public AuthException(String msg) { super(msg); }
	}

	/** Pozwala przerwac oczekiwanie (np. gdy gracz zamknie ekran). */
	public interface Cancel { boolean cancelled(); }

	public static DeviceCode requestDeviceCode() throws IOException, AuthException {
		Http.Response r = Http.postForm(DEVICE_URL,
				"client_id=" + CLIENT_ID + "&scope=" + enc(SCOPE) + "&response_type=device_code");
		JsonObject o = Json.parse(r.body);
		if (!r.ok() || o == null) throw new AuthException(Msg.of("apzzy.err.http", "Microsoft (device code)", r.code));
		return new DeviceCode(Json.str(o, "user_code"), Json.str(o, "verification_uri"), Json.str(o, "device_code"),
				o.has("interval") ? o.get("interval").getAsInt() : 5,
				o.has("expires_in") ? o.get("expires_in").getAsInt() : 900);
	}

	/** Czeka az gracz wpisze kod, potem robi pelne logowanie. Blokujace - wolaj w osobnym watku. */
	public static Account pollAndLogin(DeviceCode code, Cancel cancel) throws IOException, AuthException, InterruptedException {
		long deadline = System.currentTimeMillis() + code.expiresInSec * 1000L;
		long interval = Math.max(1, code.intervalSec) * 1000L;
		while (System.currentTimeMillis() < deadline) {
			// krotkie drzemki, zeby anulowanie dzialalo od razu
			for (long slept = 0; slept < interval; slept += 250) {
				if (cancel != null && cancel.cancelled()) throw new InterruptedException("cancelled");
				Thread.sleep(250);
			}
			Http.Response r;
			try {
				r = Http.postForm(TOKEN_URL, "client_id=" + CLIENT_ID
						+ "&grant_type=" + enc("urn:ietf:params:oauth:grant-type:device_code")
						+ "&device_code=" + enc(code.deviceCode));
			} catch (IOException e) {
				continue; // chwilowy brak sieci: kod jest dalej wazny, probujemy do jego wygasniecia
			}
			if (r.code >= 500) continue; // chwilowa awaria po stronie Microsoft
			JsonObject o = Json.parse(r.body);
			if (r.ok() && o != null) {
				Account a = loginWithMsa(Json.str(o, "access_token"), Json.str(o, "refresh_token"));
				// gracz mogl zamknac ekran, gdy trwaly ostatnie zapytania - wtedy nic juz nie zmieniamy
				if (cancel != null && cancel.cancelled()) throw new InterruptedException("cancelled");
				return a;
			}
			String err = Json.str(o, "error");
			if ("authorization_pending".equals(err)) continue;
			if ("slow_down".equals(err)) { interval += 5000; continue; }
			if ("expired_token".equals(err)) break;
			if ("authorization_declined".equals(err)) throw new AuthException(Msg.of("apzzy.err.declined"));
			throw new AuthException(Msg.of("apzzy.err.microsoft", err == null ? "HTTP " + r.code : err));
		}
		throw new AuthException(Msg.of("apzzy.err.code_expired"));
	}

	/** Odswieza konto MS (nowy token Minecrafta i nowy refresh token). */
	public static Account refresh(Account acc) throws IOException, AuthException {
		if (acc.refreshToken == null) throw new AuthException(Msg.of("apzzy.err.no_refresh"));
		Http.Response r = Http.postForm(TOKEN_URL, "client_id=" + CLIENT_ID + "&grant_type=refresh_token"
				+ "&scope=" + enc(SCOPE) + "&refresh_token=" + enc(acc.refreshToken));
		JsonObject o = Json.parse(r.body);
		if (r.code == 400 || r.code == 401) throw new AuthException(Msg.of("apzzy.err.session_expired", r.code));
		if (!r.ok() || o == null) throw new AuthException(Msg.of("apzzy.err.http", "Microsoft", r.code));
		String newRefresh = Json.str(o, "refresh_token"); // serwer moze go pominac, wtedy stary jest dalej wazny
		return loginWithMsa(Json.str(o, "access_token"), newRefresh != null ? newRefresh : acc.refreshToken);
	}

	private static Account loginWithMsa(String msaToken, String refreshToken) throws IOException, AuthException {
		// 1) Xbox Live user token. Tokeny z login.live.com przyjmowane sa z "t=" albo bez prefiksu - probujemy po kolei.
		Http.Response xbl = null;
		for (String prefix : new String[]{"t=", "", "d="}) {
			JsonObject props = new JsonObject();
			props.addProperty("AuthMethod", "RPS");
			props.addProperty("SiteName", "user.auth.xboxlive.com");
			props.addProperty("RpsTicket", prefix + msaToken);
			JsonObject req = new JsonObject();
			req.add("Properties", props);
			req.addProperty("RelyingParty", "http://auth.xboxlive.com");
			req.addProperty("TokenType", "JWT");
			xbl = Http.postJson("https://user.auth.xboxlive.com/user/authenticate", req.toString());
			if (xbl.ok()) break;
		}
		if (!xbl.ok()) throw new AuthException(Msg.of("apzzy.err.http", "Xbox Live", xbl.code));
		String xblToken = Json.str(Json.parse(xbl.body), "Token");

		// 2) XSTS dla Minecrafta
		JsonObject xprops = new JsonObject();
		xprops.addProperty("SandboxId", "RETAIL");
		JsonArray tokens = new JsonArray();
		tokens.add(new JsonPrimitive(xblToken));
		xprops.add("UserTokens", tokens);
		JsonObject xreq = new JsonObject();
		xreq.add("Properties", xprops);
		xreq.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
		xreq.addProperty("TokenType", "JWT");
		Http.Response xsts = Http.postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xreq.toString());
		if (!xsts.ok()) {
			String xerr = Json.str(Json.parse(xsts.body), "XErr");
			if ("2148916233".equals(xerr)) throw new AuthException(Msg.of("apzzy.err.no_xbox"));
			if ("2148916238".equals(xerr)) throw new AuthException(Msg.of("apzzy.err.child"));
			throw new AuthException(Msg.of("apzzy.err.http", "XSTS", xsts.code + (xerr == null ? "" : " XErr " + xerr)));
		}
		JsonObject xo = Json.parse(xsts.body);
		String xstsToken = Json.str(xo, "Token");
		JsonObject xui = xo.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject();
		String uhs = Json.str(xui, "uhs");
		String xuid = Json.str(xui, "xid");

		// 3) Token Minecrafta
		JsonObject mreq = new JsonObject();
		mreq.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + xstsToken);
		Http.Response mc = Http.postJson("https://api.minecraftservices.com/authentication/login_with_xbox", mreq.toString());
		JsonObject mo = Json.parse(mc.body);
		if (!mc.ok() || mo == null) throw new AuthException(Msg.of("apzzy.err.http", "Minecraft login", mc.code));
		String mcToken = Json.str(mo, "access_token");
		long expiresIn = mo.has("expires_in") ? mo.get("expires_in").getAsLong() : 86400L;

		// 4) Profil (nick + UUID). 404 = konto bez kupionej Javy.
		Http.Response prof = Http.get("https://api.minecraftservices.com/minecraft/profile", mcToken);
		if (prof.code == 404) throw new AuthException(Msg.of("apzzy.err.no_java"));
		JsonObject po = Json.parse(prof.body);
		if (!prof.ok() || po == null) throw new AuthException(Msg.of("apzzy.err.http", "Minecraft profile", prof.code));

		Account a = new Account();
		a.type = Account.Type.MICROSOFT;
		a.name = Json.str(po, "name");
		a.uuid = dashify(Json.str(po, "id"));
		a.accessToken = mcToken;
		a.refreshToken = refreshToken;
		a.xuid = xuid;
		a.expiresAt = System.currentTimeMillis() + expiresIn * 1000L;
		return a;
	}

	static String dashify(String id) {
		if (id.indexOf('-') >= 0) return id;
		return id.substring(0, 8) + "-" + id.substring(8, 12) + "-" + id.substring(12, 16) + "-"
				+ id.substring(16, 20) + "-" + id.substring(20);
	}

	private static String enc(String s) {
		try {
			return URLEncoder.encode(s, "UTF-8");
		} catch (UnsupportedEncodingException e) {
			throw new RuntimeException(e);
		}
	}

	private MicrosoftAuth() {}
}
