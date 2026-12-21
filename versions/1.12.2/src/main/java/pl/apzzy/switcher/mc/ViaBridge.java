package pl.apzzy.switcher.mc;

import com.viaversion.fabric.common.config.VFConfig;
import com.viaversion.fabric.common.util.ProtocolUtils;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.api.protocol.version.VersionType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.widget.ButtonWidget;

/**
 * Jedyne miejsce, ktore dotyka wbudowanego ViaFabric legacy (0.4.21+130-legacy, MC 1.12.2).
 * Wersje serwera ustawiamy przez VFConfig (client-side-version / enable-client-side),
 * tak samo jak robi to ekran ViaFabric.
 */
public final class ViaBridge {
	/** Klasa ViaFabric dla tej wersji MC (pole static VFConfig config). */
	private static final String VF_CLASS = "com.viaversion.fabric.mc1122.ViaFabric";
	/** Wersja natywna klienta. */
	public static final String NATIVE_NAME = "1.12.2";
	/** -1 w configu ViaFabric = automatyczne wykrywanie wersji serwera. */
	public static final int AUTO = -1;

	private static VFConfig config;
	private static boolean lookedUp;

	private static VFConfig config() {
		if (!lookedUp) {
			lookedUp = true;
			try {
				config = (VFConfig) Class.forName(VF_CLASS).getField("config").get(null);
			} catch (Throwable t) {
				SwitcherMod.LOGGER.warn("ViaFabric niedostepny: {}", t.toString());
			}
		}
		return config;
	}

	public static boolean available() {
		try {
			return config() != null;
		} catch (Throwable t) {
			return false;
		}
	}

	/** Chowamy domyslny przycisk "ViaFabric" w multiplayer - zamiast niego jest nasz. */
	public static void hideDefaultButton() {
		if (!available()) return;
		try {
			if (!config.isHideButton()) config.setHideButton(true); // tylko w pamieci
		} catch (Throwable t) {
			SwitcherMod.LOGGER.warn("Nie mozna schowac przycisku ViaFabric", t);
		}
	}

	/** Dodatkowo chowamy przycisk ViaFabric, gdyby juz byl dodany do ekranu. */
	public static void hideButtons(List<ButtonWidget> buttons) {
		for (ButtonWidget b : buttons) {
			if (b.getClass().getName().startsWith("com.viaversion.fabric")) b.visible = false;
		}
	}

	/** Protokol docelowy: AUTO, numer protokolu, albo null gdy transformacja wylaczona (wersja natywna). */
	public static Integer targetProtocol() {
		if (!available()) return null;
		if (!config.isClientSideEnabled()) return null;
		return config.getClientSideVersion();
	}

	public static boolean isTarget(ProtocolVersion v) {
		Integer t = targetProtocol();
		return t != null && t == v.getVersion();
	}

	public static String targetName() {
		if (!available()) return "?";
		Integer t = targetProtocol();
		if (t == null) return NATIVE_NAME;
		if (t == AUTO) return T.t("apzzy.version.auto");
		ProtocolVersion v = ProtocolVersion.getProtocol(t);
		return v.isKnown() ? v.getName() : String.valueOf(t);
	}

	/** null = wersja natywna (bez transformacji), AUTO = wykrywanie, inaczej numer protokolu. */
	public static void setTarget(Integer protocol) {
		if (!available()) return;
		if (protocol == null) {
			config.setClientSideEnabled(false);
		} else {
			config.setClientSideEnabled(true);
			config.setClientSideVersion(protocol);
		}
		try {
			config.save();
		} catch (Throwable t) {
			SwitcherMod.LOGGER.warn("Nie mozna zapisac configu ViaFabric", t);
		}
	}

	public static String displayName(ProtocolVersion v) {
		return v.getName();
	}

	/** Wydania Javy od 1.8 wzwyz, ktore ViaFabric potrafi obsluzyc z tego klienta. Najnowsze na gorze. */
	public static List<ProtocolVersion> versions() {
		List<ProtocolVersion> out = new ArrayList<ProtocolVersion>();
		if (!available()) return out;
		for (ProtocolVersion v : ProtocolVersion.getProtocols()) {
			if (v.getVersionType() != VersionType.RELEASE || !v.newerThanOrEqualTo(ProtocolVersion.v1_8)) continue;
			boolean ok;
			try {
				ok = ProtocolUtils.isSupportedClientSide(v);
			} catch (Throwable t) {
				ok = true;
			}
			if (ok) out.add(v);
		}
		Collections.sort(out, (a, b) -> a.equals(b) ? 0 : (a.newerThanOrEqualTo(b) ? -1 : 1));
		return out;
	}

	private ViaBridge() {}
}
