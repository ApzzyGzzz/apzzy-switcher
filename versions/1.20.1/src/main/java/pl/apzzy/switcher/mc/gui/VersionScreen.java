package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import net.raphimc.vialoader.util.VersionEnum;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.apzzy.switcher.mc.ViaBridge;

/** Nasz wybor wersji serwera (Java 1.8 - 26.3 + Bedrock) na silniku ViaFabricPlus. */
public final class VersionScreen extends Screen {
	private static final int COLS = 4, ROWS = 7;
	private final Screen parent;
	private int page;

	public VersionScreen(Screen parent) {
		super(Component.literal(T.t("apzzy.version.title")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		List<VersionEnum> all = ViaBridge.versions();
		int perPage = COLS * ROWS;
		int pages = Math.max(1, (all.size() + perPage - 1) / perPage);
		page = Math.min(page, pages - 1);
		VersionEnum target = ViaBridge.target();

		Component head = Component.literal(T.t("apzzy.version.current", ViaBridge.displayName(target)));
		addRenderableWidget(new StringWidget((width - font.width(head)) / 2, 12, font.width(head), 10, head, font));

		int bw = 96, gap = 4;
		int x0 = (width - (COLS * bw + (COLS - 1) * gap)) / 2;
		int y0 = 32;
		int start = page * perPage;
		for (int i = start; i < Math.min(all.size(), start + perPage); i++) {
			final VersionEnum v = all.get(i);
			int idx = i - start;
			String label = (v.equals(target) ? "> " : "") + ViaBridge.displayName(v);
			Button b = Button.builder(Component.literal(label), btn -> {
				ViaBridge.setTarget(v);
				rebuildWidgets();
			}).bounds(x0 + (idx % COLS) * (bw + gap), y0 + (idx / COLS) * 24, bw, 20).build();
			addRenderableWidget(b);
		}

		int by = height - 28;
		Button prev = Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); }).bounds(width / 2 - 154, by, 20, 20).build();
		prev.active = page > 0;
		addRenderableWidget(prev);
		Button next = Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); }).bounds(width / 2 - 130, by, 20, 20).build();
		next.active = page < pages - 1;
		addRenderableWidget(next);
		addRenderableWidget(Button.builder(Component.literal(T.t("apzzy.version.via_settings")), b -> ViaBridge.openAdvancedSettings(this))
				.bounds(width / 2 - 106, by, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal(T.t("apzzy.done")), b -> onClose()).bounds(width / 2 - 2, by, 156, 20).build());
	}

	/** W tej wersji MC Screen.render nie rysuje tla sam. */
	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		renderBackground(g);
		super.render(g, mouseX, mouseY, delta);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
