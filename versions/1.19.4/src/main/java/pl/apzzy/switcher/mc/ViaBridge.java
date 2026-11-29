package pl.apzzy.switcher.mc;

import de.florianmichael.viafabricplus.ViaFabricPlus;
import de.florianmichael.viafabricplus.screen.impl.settings.SettingsScreen;
import java.util.ArrayList;
import java.util.List;
import de.florianmichael.viafabricplus.protocolhack.ProtocolHack;
import net.minecraft.client.gui.screens.Screen;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.raphimc.vialoader.util.VersionEnum;

/**
 * Jedyne miejsce, ktore dotyka wbudowanego ViaFabricPlus (MC 1.19.4 -> VFP 2.7.5, Bedrock wbudowany).
 * Stary VFP 2.x: wersje to {@link VersionEnum} z ViaLoadera, cel ustawia statyczne ProtocolHack.setTargetVersion.
 */
public final class ViaBridge {
	public static boolean available() {
		try {
			return ViaFabricPlus.INSTANCE != null && ProtocolHack.getTargetVersion() != null;
		} catch (Throwable t) {
			return false;
		}
	}

	/** VFP 2.x nie ma opcji "brak" dla swojego przycisku - po prostu go usuwamy z ekranu (zamiast niego jest nasz). */
	public static void hideDefaultButton(Screen screen) {
		try {
			Screens.getButtons(screen).removeIf(w -> "ViaFabricPlus".equals(w.getMessage().getString()));
		} catch (Throwable t) {
			SwitcherMod.LOGGER.warn("Nie mozna schowac przycisku ViaFabricPlus", t);
		}
	}

	public static VersionEnum target() {
		return ProtocolHack.getTargetVersion();
	}

	public static void setTarget(VersionEnum v) {
		ProtocolHack.setTargetVersion(v);
	}

	public static String targetName() {
		if (!available()) return "?";
		return displayName(target());
	}

	public static boolean isBedrock(VersionEnum v) {
		return v == VersionEnum.bedrockLatest || v.getName().toLowerCase().contains("bedrock");
	}

	/** Nazwa do wyswietlenia w naszym GUI. */
	public static String displayName(VersionEnum v) {
		String n = v.getName().replace(" (Work in progress)", "");
		return isBedrock(v) && !n.toLowerCase().contains("bedrock") ? "Bedrock " + n : n;
	}

	/** Bedrock i wszystkie wydania Javy od 1.8 wzwyz. Najnowsze na gorze. */
	public static List<VersionEnum> versions() {
		List<VersionEnum> java = new ArrayList<>();
		List<VersionEnum> bedrock = new ArrayList<>();
		for (VersionEnum v : VersionEnum.SORTED_VERSIONS) {
			if (isBedrock(v)) bedrock.add(v);
			else if (v.name().startsWith("r") && v.isNewerThanOrEqualTo(VersionEnum.r1_8)) java.add(v);
		}
		java.sort((a, b) -> a == b ? 0 : (a.isNewerThan(b) ? -1 : 1));
		List<VersionEnum> out = new ArrayList<>(bedrock);
		out.addAll(java);
		return out;
	}

	public static void openAdvancedSettings(Screen parent) {
		SettingsScreen.INSTANCE.open(parent);
	}

	private ViaBridge() {}
}
