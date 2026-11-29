package pl.apzzy.switcher.mc;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.api.settings.AbstractSetting;
import com.viaversion.viafabricplus.api.settings.SettingGroup;
import com.viaversion.viafabricplus.api.settings.type.ModeSetting;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.api.protocol.version.VersionType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Jedyne miejsce, ktore dotyka wbudowanego ViaFabricPlus (MC 1.21.4 -> VFP 4.0.5-BACKPORT, Bedrock wbudowany). */
public final class ViaBridge {
	private static boolean vfpButtonHidden;

	public static boolean available() {
		try {
			return ViaFabricPlus.getImpl() != null;
		} catch (Throwable t) {
			return false;
		}
	}

	/** Chowamy domyslny przycisk VFP - zamiast niego jest nasz. */
	public static void hideDefaultButton() {
		if (vfpButtonHidden || !available()) return;
		try {
			for (SettingGroup g : ViaFabricPlus.getImpl().settingGroups()) {
				for (AbstractSetting<?> s : g.getSettings()) {
					if (s instanceof ModeSetting m && s.getName().getContents() instanceof TranslatableContents tc
							&& tc.getKey().endsWith("multiplayer_screen_button_orientation")) {
						m.setValue(0); // "none"
						vfpButtonHidden = true;
					}
				}
			}
		} catch (Throwable t) {
			SwitcherMod.LOGGER.warn("Nie mozna schowac przycisku ViaFabricPlus", t);
		}
	}

	public static ProtocolVersion target() {
		return ViaFabricPlus.getImpl().getTargetVersion();
	}

	public static void setTarget(ProtocolVersion v) {
		ViaFabricPlus.getImpl().setTargetVersion(v);
	}

	public static String targetName() {
		if (!available()) return "?";
		return displayName(target());
	}

	private static ProtocolVersion bedrockLatest;
	private static boolean bedrockLookedUp;

	/** ViaBedrock rejestruje Bedrocka jako zwykla wersje (np. "1.21.111"), wiec szukamy jej po klasie ViaBedrock. */
	private static ProtocolVersion bedrockLatest() {
		if (!bedrockLookedUp) {
			bedrockLookedUp = true;
			try {
				bedrockLatest = (ProtocolVersion) Class.forName("net.raphimc.viabedrock.api.BedrockProtocolVersion")
						.getField("bedrockLatest").get(null);
			} catch (Throwable ignored) {
				// brak ViaBedrock
			}
		}
		return bedrockLatest;
	}

	public static boolean isBedrock(ProtocolVersion v) {
		ProtocolVersion b = bedrockLatest();
		return (b != null && b.equals(v)) || v.getName().toLowerCase().contains("bedrock");
	}

	/** Nazwa do wyswietlenia w naszym GUI. */
	public static String displayName(ProtocolVersion v) {
		String n = v.getName().replace(" (Work in progress)", "");
		return isBedrock(v) && !n.toLowerCase().contains("bedrock") ? "Bedrock " + n : n;
	}

	/** Bedrock i wszystkie wydania Javy od 1.8 wzwyz. Najnowsze na gorze. */
	public static List<ProtocolVersion> versions() {
		List<ProtocolVersion> java = new ArrayList<>();
		List<ProtocolVersion> bedrock = new ArrayList<>();
		for (ProtocolVersion v : ProtocolVersion.getProtocols()) {
			if (isBedrock(v)) bedrock.add(v);
			else if (v.getVersionType() == VersionType.RELEASE && v.newerThanOrEqualTo(ProtocolVersion.v1_8)) java.add(v);
		}
		java.sort((a, b) -> a.equals(b) ? 0 : (a.newerThanOrEqualTo(b) ? -1 : 1));
		List<ProtocolVersion> out = new ArrayList<>(bedrock);
		out.addAll(java);
		return out;
	}

	public static void openAdvancedSettings(Screen parent) {
		ViaFabricPlus.getImpl().openSettingsScreen(parent);
	}

	private ViaBridge() {}
}
