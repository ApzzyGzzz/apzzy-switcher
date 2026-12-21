package pl.apzzy.switcher.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Pilnuje, zeby kazdy jezyk mial wszystkie napisy, ktorych uzywa kod dowolnej wersji MC. */
class LangFilesTest {
	private static final Path LANG = Paths.get("../common/resources/assets/apzzy-switcher/lang");
	private static final Pattern USED = Pattern.compile("(?:T\\.t|Msg\\.of)\\(\"(apzzy\\.[a-z0-9_.]+)\"");
	private static final Pattern ARG = Pattern.compile("%s");

	private static String text(Path p) {
		try {
			return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Map<String, String> lang(Path p) {
		JsonObject o = Json.parse(text(p));
		assertNotNull(o, p + " nie jest poprawnym JSON-em");
		Map<String, String> out = new TreeMap<>();
		for (Map.Entry<String, JsonElement> e : o.entrySet()) out.put(e.getKey(), e.getValue().getAsString());
		return out;
	}

	private static long args(String s) {
		Matcher m = ARG.matcher(s);
		long n = 0;
		while (m.find()) n++;
		return n;
	}

	@Test
	void englishHasExactlyTheTextsUsedInCode() throws IOException {
		TreeSet<String> used = new TreeSet<>();
		for (String root : new String[]{"../versions", "src/main/java"}) {
			try (Stream<Path> files = Files.walk(Paths.get(root))) {
				List<Path> sources = files.filter(p -> p.toString().replace('\\', '/').contains("src/main/java") && p.toString().endsWith(".java"))
						.collect(Collectors.toList());
				for (Path p : sources) {
					Matcher m = USED.matcher(text(p));
					while (m.find()) used.add(m.group(1));
				}
			}
		}
		assertFalse(used.isEmpty());
		assertEquals(used, new TreeSet<>(lang(LANG.resolve("en_us.json")).keySet()));
	}

	@Test
	void everyLanguageIsComplete() throws IOException {
		Map<String, String> en = lang(LANG.resolve("en_us.json"));
		try (Stream<Path> files = Files.list(LANG)) {
			for (Path p : files.collect(Collectors.toList())) {
				assertTrue(p.getFileName().toString().matches("[a-z]{2,3}_[a-z]{2}\\.json"), "zla nazwa pliku: " + p.getFileName());
				Map<String, String> other = lang(p);
				assertEquals(en.keySet(), other.keySet(), p.getFileName().toString());
				en.forEach((k, v) -> assertEquals(args(v), args(other.get(k)), p.getFileName() + ": liczba %s w " + k));
			}
		}
	}
}
