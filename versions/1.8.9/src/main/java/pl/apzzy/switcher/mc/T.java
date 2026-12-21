package pl.apzzy.switcher.mc;

import net.minecraft.client.resource.language.I18n;
import pl.apzzy.switcher.core.Msg;

/** Tlumaczenia napisow moda (pliki assets/apzzy-switcher/lang/*). */
public final class T {
	public static String t(String key, Object... args) {
		return I18n.translate(key, args);
	}

	/** Komunikat z core: zakodowany klucz (Msg) albo zwykly tekst, np. z wyjatku Javy. */
	public static String err(String s) {
		if (s == null) return "";
		if (!Msg.isKey(s)) return s;
		String[] p = Msg.split(s);
		Object[] args = new Object[p.length - 1];
		System.arraycopy(p, 1, args, 0, args.length);
		return t(p[0], args);
	}

	private T() {}
}
