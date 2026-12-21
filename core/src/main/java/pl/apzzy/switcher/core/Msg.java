package pl.apzzy.switcher.core;

/**
 * Komunikat do przetlumaczenia przez GUI: klucz z plikow jezykowych + argumenty.
 * Core nie zna Minecrafta, wiec przekazuje klucz zakodowany w zwyklym Stringu:
 * "klucz\u001Farg1\u001Farg2". Warstwa wersji MC tlumaczy go przez I18n.
 */
public final class Msg {
	public static final char SEP = '\u001F';
	public static final String PREFIX = "apzzy.";

	public static String of(String key, Object... args) {
		StringBuilder sb = new StringBuilder(key);
		for (Object a : args) sb.append(SEP).append(a == null ? "" : String.valueOf(a));
		return sb.toString();
	}

	/** Czy tekst jest zakodowanym kluczem (a nie zwyklym komunikatem, np. z wyjatku Javy). */
	public static boolean isKey(String s) {
		if (s == null || !s.startsWith(PREFIX)) return false;
		int end = s.indexOf(SEP);
		String key = end < 0 ? s : s.substring(0, end);
		return key.indexOf(' ') < 0;
	}

	/** [klucz, arg1, arg2...] */
	public static String[] split(String s) {
		java.util.List<String> parts = new java.util.ArrayList<String>();
		int from = 0;
		for (int i = 0; i < s.length(); i++) {
			if (s.charAt(i) == SEP) {
				parts.add(s.substring(from, i));
				from = i + 1;
			}
		}
		parts.add(s.substring(from));
		return parts.toArray(new String[0]);
	}

	private Msg() {}
}
