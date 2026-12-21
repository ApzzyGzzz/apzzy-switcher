package pl.apzzy.switcher.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Minimalny klient HTTP na HttpURLConnection (dziala na Javie 8). */
final class Http {
	static final class Response {
		final int code;
		final String body;
		Response(int code, String body) { this.code = code; this.body = body; }
		boolean ok() { return code >= 200 && code < 300; }
	}

	/** Podmieniane tylko w testach, zeby sprawdzic logowanie bez prawdziwych serwerow. */
	interface Transport {
		Response request(String method, String url, String contentType, String body, String bearer) throws IOException;
	}

	static final Transport NETWORK = Http::send;
	static volatile Transport transport = NETWORK;

	static Response request(String method, String url, String contentType, String body, String bearer) throws IOException {
		return transport.request(method, url, contentType, body, bearer);
	}

	private static Response send(String method, String url, String contentType, String body, String bearer) throws IOException {
		HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
		c.setRequestMethod(method);
		c.setConnectTimeout(15000);
		c.setReadTimeout(20000);
		c.setRequestProperty("Accept", "application/json");
		if (bearer != null) c.setRequestProperty("Authorization", "Bearer " + bearer);
		if (body != null) {
			c.setDoOutput(true);
			c.setRequestProperty("Content-Type", contentType);
			byte[] data = body.getBytes(StandardCharsets.UTF_8);
			OutputStream os = c.getOutputStream();
			try { os.write(data); } finally { os.close(); }
		}
		int code = c.getResponseCode();
		InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
		String text = "";
		if (in != null) {
			try {
				ByteArrayOutputStream bos = new ByteArrayOutputStream();
				byte[] buf = new byte[4096];
				int n;
				while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
				text = new String(bos.toByteArray(), StandardCharsets.UTF_8);
			} finally { in.close(); }
		}
		return new Response(code, text);
	}

	static Response postForm(String url, String form) throws IOException {
		return request("POST", url, "application/x-www-form-urlencoded", form, null);
	}

	static Response postJson(String url, String json) throws IOException {
		return request("POST", url, "application/json", json, null);
	}

	static Response get(String url, String bearer) throws IOException {
		return request("GET", url, null, null, bearer);
	}

	private Http() {}
}
