package pl.apzzy.switcher.mc.gui;

import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import pl.apzzy.switcher.mc.ViaBridge;

/** Nasz wybor wersji serwera (Java 1.8+) na silniku ViaFabric. Pozycja null = "Auto". */
public final class VersionScreen extends BaseScreen {
	private static final int COLS = 4, ROWS = 7;
	private final Screen parent;
	private int page;

	public VersionScreen(Screen parent) {
		super("Wersja serwera");
		this.parent = parent;
	}

	@Override
	protected void build() {
		List<ProtocolVersion> all = ViaBridge.versions();
		int perPage = COLS * ROWS;
		int pages = Math.max(1, (all.size() + perPage - 1) / perPage);
		page = Math.min(page, pages - 1);
		ProtocolVersion target = ViaBridge.target();

		label("Wersja serwera: " + ViaBridge.displayName(target), 12, 0xFFFFFF);

		int bw = 96, gap = 4;
		int x0 = (width - (COLS * bw + (COLS - 1) * gap)) / 2;
		int y0 = 32;
		int start = page * perPage;
		for (int i = start; i < Math.min(all.size(), start + perPage); i++) {
			final ProtocolVersion v = all.get(i);
			int idx = i - start;
			String label = (Objects.equals(v, target) ? "> " : "") + ViaBridge.displayName(v);
			button(label, x0 + (idx % COLS) * (bw + gap), y0 + (idx / COLS) * 24, bw, 20, btn -> {
				ViaBridge.setTarget(v);
				rebuild();
			});
		}

		int by = height - 28;
		Button prev = button("<", width / 2 - 154, by, 20, 20, b -> { page--; rebuild(); });
		prev.active = page > 0;
		Button next = button(">", width / 2 - 130, by, 20, 20, b -> { page++; rebuild(); });
		next.active = page < pages - 1;
		if (ViaBridge.hasAdvancedSettings()) {
			button("Ustawienia Via", width / 2 - 106, by, 100, 20, b -> ViaBridge.openAdvancedSettings(this));
			button("Gotowe", width / 2 - 2, by, 156, 20, b -> onClose());
		} else {
			button("Gotowe", width / 2 - 106, by, 260, 20, b -> onClose());
		}
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
