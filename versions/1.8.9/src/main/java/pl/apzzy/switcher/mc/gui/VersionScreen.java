package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import pl.apzzy.switcher.mc.ActionButton;
import pl.apzzy.switcher.mc.ViaBridge;

/** Nasz wybor wersji serwera na silniku ViaFabric legacy. */
public final class VersionScreen extends Screen {
	private static final int COLS = 4, ROWS = 6;
	private final Screen parent;
	private int page;
	private String pageLabel = "";

	public VersionScreen(Screen parent) {
		this.parent = parent;
	}

	@Override
	public void init() {
		buttons.clear();
		List<ProtocolVersion> all = ViaBridge.versions();
		int perPage = COLS * ROWS;
		int pages = Math.max(1, (all.size() + perPage - 1) / perPage);
		page = Math.max(0, Math.min(page, pages - 1));
		Integer target = ViaBridge.targetProtocol();

		int bw = 96, gap = 4;
		int x0 = (width - (COLS * bw + (COLS - 1) * gap)) / 2;
		// wiersz specjalny: natywna (bez Via) i automatyczne wykrywanie
		buttons.add(new ActionButton(x0, 28, bw * 2 + gap, 20,
				(target == null ? "> " : "") + ViaBridge.NATIVE_NAME + " " + T.t("apzzy.version.native"), () -> select(null)));
		buttons.add(new ActionButton(x0 + 2 * (bw + gap), 28, bw * 2 + gap, 20,
				(target != null && target == ViaBridge.AUTO ? "> " : "") + T.t("apzzy.version.auto_detect"), () -> select(ViaBridge.AUTO)));

		int y0 = 56;
		int start = page * perPage;
		for (int i = start; i < Math.min(all.size(), start + perPage); i++) {
			final ProtocolVersion v = all.get(i);
			int idx = i - start;
			String label = (ViaBridge.isTarget(v) ? "> " : "") + ViaBridge.displayName(v);
			buttons.add(new ActionButton(x0 + (idx % COLS) * (bw + gap), y0 + (idx / COLS) * 24, bw, 20, label,
					() -> select(v.getVersion())));
		}

		int by = height - 28;
		buttons.add(new ActionButton(width / 2 - 154, by, 20, 20, "<", () -> { page--; init(); }).active(page > 0));
		buttons.add(new ActionButton(width / 2 - 90, by, 20, 20, ">", () -> { page++; init(); }).active(page < pages - 1));
		pageLabel = (page + 1) + "/" + pages;
		buttons.add(new ActionButton(width / 2 - 2, by, 156, 20, T.t("apzzy.done"), () -> client.setScreen(parent)));
	}

	private void select(Integer protocol) {
		ViaBridge.setTarget(protocol);
		init();
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		renderBackground();
		drawCenteredString(textRenderer, T.t("apzzy.version.current", ViaBridge.targetName()), width / 2, 12, 0xFFFFFF);
		drawCenteredString(textRenderer, pageLabel, width / 2 - 112, height - 22, 0xFFFFFF);
		super.render(mouseX, mouseY, delta);
	}

	@Override
	protected void keyPressed(char c, int key) {
		if (key == 1) client.setScreen(parent);
	}
}
