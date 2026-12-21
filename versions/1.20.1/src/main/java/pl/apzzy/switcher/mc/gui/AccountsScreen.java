package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.Switcher;

/** Lista kont: klik = zaloguj (bez restartu gry), strzalki = kolejnosc, X = usun. */
public final class AccountsScreen extends Screen {
	private static final int PER_PAGE = 6;
	private final Screen parent;
	private int page;
	private String status = "";
	private boolean busy;

	public AccountsScreen(Screen parent) {
		super(Component.literal(T.t("apzzy.accounts")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		List<Account> list = Switcher.store().all();
		int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
		page = Math.min(page, pages - 1);
		int cx = width / 2;

		addText(T.t("apzzy.accounts.title", minecraft.getUser().getName()), 12, 0xFFFFFFFF);
		if (!status.isEmpty()) addText(status, 26, 0xFFFFAA55);

		int y = 42;
		for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
			final Account a = list.get(i);
			boolean current = a.name.equals(minecraft.getUser().getName())
					&& a.uuid.equalsIgnoreCase(minecraft.getUser().getProfileId().toString());
			String label = (current ? "> " : "") + a.name + (a.isMicrosoft() ? T.t("apzzy.tag.microsoft") : T.t("apzzy.tag.offline"));
			Button main = Button.builder(Component.literal(label), b -> login(a)).bounds(cx - 130, y, 196, 20).build();
			main.active = !busy;
			addRenderableWidget(main);
			addRenderableWidget(Button.builder(Component.literal("↑"), b -> { Switcher.store().move(a, -1); rebuildWidgets(); })
					.bounds(cx + 70, y, 20, 20).build());
			addRenderableWidget(Button.builder(Component.literal("↓"), b -> { Switcher.store().move(a, 1); rebuildWidgets(); })
					.bounds(cx + 92, y, 20, 20).build());
			addRenderableWidget(Button.builder(Component.literal("X"), b -> confirmDelete(a)).bounds(cx + 114, y, 20, 20).build());
			y += 24;
		}
		if (list.isEmpty()) addText(T.t("apzzy.accounts.empty"), 90, 0xFFAAAAAA);

		int by = height - 52;
		Button prev = Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); }).bounds(cx - 130, by, 20, 20).build();
		prev.active = page > 0;
		addRenderableWidget(prev);
		addRenderableWidget(new StringWidget(cx - 108, by, 40, 20, Component.literal((page + 1) + "/" + pages), font));
		Button next = Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); }).bounds(cx - 66, by, 20, 20).build();
		next.active = page < pages - 1;
		addRenderableWidget(next);
		addRenderableWidget(Button.builder(Component.literal(T.t("apzzy.accounts.add_microsoft")), b -> minecraft.setScreen(new MicrosoftLoginScreen(this)))
				.bounds(cx - 42, by, 120, 20).build());
		addRenderableWidget(Button.builder(Component.literal(T.t("apzzy.accounts.add_offline")), b -> minecraft.setScreen(new OfflineScreen(this)))
				.bounds(cx + 80, by, 54, 20).build());
		addRenderableWidget(Button.builder(Component.literal(T.t("apzzy.done")), b -> onClose()).bounds(cx - 100, height - 28, 200, 20).build());
	}

	private void addText(String text, int y, int color) {
		Component c = Component.literal(text).withStyle(s -> s.withColor(color & 0xFFFFFF));
		int w = font.width(c);
		addRenderableWidget(new StringWidget((width - w) / 2, y, w, 10, c, font));
	}

	void setStatus(String s) {
		status = s == null ? "" : s;
		rebuildWidgets();
	}

	private void login(Account a) {
		busy = true;
		setStatus(a.isMicrosoft() ? T.t("apzzy.status.logging_in", a.name) : "");
		Switcher.login(a, (acc, err) -> {
			busy = false;
			setStatus(err == null ? T.t("apzzy.status.logged_in", acc.name) : T.t("apzzy.status.error", T.err(err)));
		});
	}

	private void confirmDelete(Account a) {
		minecraft.setScreen(new ConfirmScreen(yes -> {
			if (yes) Switcher.store().remove(a);
			minecraft.setScreen(this);
		}, Component.literal(T.t("apzzy.accounts.delete", a.name)), Component.literal(T.t("apzzy.accounts.delete.warning"))));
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
