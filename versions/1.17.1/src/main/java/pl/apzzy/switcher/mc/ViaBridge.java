package pl.apzzy.switcher.mc;

import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.api.protocol.version.VersionType;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Jedyne miejsce, ktore dotyka wbudowanego ViaFabric (ViaVersion + ViaBackwards).
 * Konfiguracja ViaFabric jest w klasie zaleznej od wersji MC, wiec siegamy po nia refleksja.
 */
public final class ViaBridge {
	/** Modul ViaFabric dla tej wersji MC (pole statyczne "config"). */
	static final String VF_MAIN = "com.viaversion.fabric.mc1171.ViaFabric";
	static final String VF_CONFIG_SCREEN = "com.viaversion.fabric.mc1171.gui.ViaConfigScreen";
	/** Wartosc client-side-version oznaczajaca automatyczne wykrywanie. */
	public static final int AUTO = -1;

	private static Object config;
	private static boolean lookedUp;

	private static Object config() {
		if (!lookedUp) {
			lookedUp = true;
			try {
				config = Class.forName(VF_MAIN).getField("config").get(null);
			} catch (Throwable t) {
				SwitcherMod.LOGGER.warn(T.t("apzzy.version.unavailable"), t);
			}
		}
		return config;
	}

	private static Object call(String name, Class<?>[] types, Object... args) throws Exception {
		Object c = config();
		Method m = c.getClass().getMethod(name, types);
		return m.invoke(c, args);
	}

	public static boolean available() {
		return config() != null;
	}

	/** Chowamy domyslny przycisk ViaFabric - zamiast niego jest nasz. */
	public static void hideDefaultButton() {
		if (!available()) return;
		try {
			if (!(Boolean) call("isHideButton", new Class<?>[0])) {
				call("setHideButton", new Class<?>[] {boolean.class}, true);
				call("save", new Class<?>[0]);
			}
		} catch (Throwable t) {
			SwitcherMod.LOGGER.warn("Nie mozna schowac przycisku ViaFabric", t);
		}
	}

	/** Wybrana wersja albo null = automatycznie (wykrywanie wersji serwera). */
	public static ProtocolVersion target() {
		try {
			if (!(Boolean) call("isClientSideEnabled", new Class<?>[0])) return null;
			int id = (Integer) call("getClientSideVersion", new Class<?>[0]);
			if (id == AUTO) return null;
			ProtocolVersion v = ProtocolVersion.getProtocol(id);
			return ProtocolVersion.isRegistered(id) ? v : null;
		} catch (Throwable t) {
			return null;
		}
	}

	/** null = automatycznie. */
	public static void setTarget(ProtocolVersion v) {
		try {
			call("setClientSideEnabled", new Class<?>[] {boolean.class}, true);
			call("setClientSideVersion", new Class<?>[] {int.class}, v == null ? AUTO : v.getVersion());
			call("save", new Class<?>[0]);
		} catch (Throwable t) {
			SwitcherMod.LOGGER.warn("Nie mozna ustawic wersji ViaFabric", t);
		}
	}

	public static String targetName() {
		if (!available()) return "?";
		return displayName(target());
	}

	/** Nazwa do wyswietlenia w naszym GUI. */
	public static String displayName(ProtocolVersion v) {
		if (v == null) return T.t("apzzy.version.auto");
		return v.getName().replace(" (Work in progress)", "");
	}

	/** "Auto" (null) i wszystkie wydania Javy od 1.8 wzwyz. Najnowsze na gorze. */
	public static List<ProtocolVersion> versions() {
		List<ProtocolVersion> java = new ArrayList<>();
		for (ProtocolVersion v : ProtocolVersion.getProtocols()) {
			if (v.getVersionType() == VersionType.RELEASE && v.newerThanOrEqualTo(ProtocolVersion.v1_8)) java.add(v);
		}
		java.sort((a, b) -> a.equals(b) ? 0 : (a.newerThanOrEqualTo(b) ? -1 : 1));
		List<ProtocolVersion> out = new ArrayList<>();
		out.add(null);
		out.addAll(java);
		return out;
	}

	public static boolean hasAdvancedSettings() {
		try {
			Class.forName(VF_CONFIG_SCREEN);
			return true;
		} catch (Throwable t) {
			return false;
		}
	}

	public static void openAdvancedSettings(Screen parent) {
		try {
			Screen s = (Screen) Class.forName(VF_CONFIG_SCREEN).getConstructor(Screen.class).newInstance(parent);
			Minecraft.getInstance().setScreen(s);
		} catch (Throwable t) {
			SwitcherMod.LOGGER.warn("Nie mozna otworzyc ustawien ViaFabric", t);
		}
	}

	private ViaBridge() {}
}
