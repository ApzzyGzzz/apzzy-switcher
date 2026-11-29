package pl.apzzy.switcher.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Gson jest w kazdej wersji MC (1.8 ma 2.2.4), wiec uzywamy tylko starego API. */
final class Json {
	static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	static JsonObject parse(String s) {
		try {
			return GSON.fromJson(s, JsonObject.class);
		} catch (RuntimeException e) {
			return null;
		}
	}

	static String str(JsonObject o, String key) {
		if (o == null) return null;
		JsonElement e = o.get(key);
		return e == null || e.isJsonNull() ? null : e.getAsString();
	}

	private Json() {}
}
