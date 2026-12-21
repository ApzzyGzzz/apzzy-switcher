package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import java.util.List;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.ActionButton;

/** Lista kont: klik = zaloguj (bez restartu gry), strzalki = kolejnosc, X = usun. */
public final class AccountsScreen extends Screen {
	private static final int PER_PAGE = 6;
	private static final int CONFIRM_DELETE = 4101;
	private final Screen parent;
	private int page;
	private String status = "";
	private String pageLabel = "";
	private boolean busy;
	private boolean empty;
	private Account pendingDelete;

	public AccountsScreen(Screen parent) {
		this.parent = parent;
	}

	private String currentName() { return client.getSession().getUsername(); }

	@Override
	public void init() {
		buttons.clear();
		List<Account> list = Switcher.store().all();
		empty = list.isEmpty();
		int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
		page = Math.max(0, Math.min(page, pages - 1));
		int cx = width / 2;
		String curUuid = client.getSession().getUuid();

		int y = 42;
		for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
			final Account a = list.get(i);
			boolean current = a.name.equals(currentName()) && a.uuid.replace("-", "").equalsIgnoreCase(curUuid);
			String label = (current ? "> " : "") + a.name + (a.isMicrosoft() ? T.t("apzzy.tag.microsoft") : T.t("apzzy.tag.offline"));
			buttons.add(new ActionButton(cx - 130, y, 196, 20, label, () -> login(a)).active(!busy));
			buttons.add(new ActionButton(cx + 70, y, 20, 20, "^", () -> { Switcher.store().move(a, -1); init(); }));
			buttons.add(new ActionButton(cx + 92, y, 20, 20, "v", () -> { Switcher.store().move(a, 1); init(); }));
			buttons.add(new ActionButton(cx + 114, y, 20, 20, "X", () -> confirmDelete(a)));
			y += 24;
		}

		int by = height - 52;
		buttons.add(new ActionButton(cx - 130, by, 20, 20, "<", () -> { page--; init(); }).active(page > 0));
		buttons.add(new ActionButton(cx - 66, by, 20, 20, ">", () -> { page++; init(); }).active(page < pages - 1));
		pageLabel = (page + 1) + "/" + pages;
		buttons.add(new ActionButton(cx - 42, by, 120, 20, T.t("apzzy.accounts.add_microsoft"), () -> client.setScreen(new MicrosoftLoginScreen(this))));
		buttons.add(new ActionButton(cx + 80, by, 54, 20, T.t("apzzy.accounts.add_offline"), () -> client.setScreen(new OfflineScreen(this))));
		buttons.add(new ActionButton(cx - 100, height - 28, 200, 20, T.t("apzzy.done"), () -> client.setScreen(parent)));
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		renderBackground();
		drawCenteredString(textRenderer, T.t("apzzy.accounts.title", currentName()), width / 2, 12, 0xFFFFFF);
		if (!status.isEmpty()) drawCenteredString(textRenderer, status, width / 2, 26, 0xFFAA55);
		if (empty) drawCenteredString(textRenderer, T.t("apzzy.accounts.empty"), width / 2, 90, 0xAAAAAA);
		drawCenteredString(textRenderer, pageLabel, width / 2 - 88, height - 46, 0xFFFFFF);
		super.render(mouseX, mouseY, delta);
	}

	public void setStatus(String s) {
		status = s == null ? "" : s;
		if (client != null && client.currentScreen == this) init();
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
		pendingDelete = a;
		client.setScreen(new ConfirmScreen(this, T.t("apzzy.accounts.delete", a.name), T.t("apzzy.accounts.delete.warning"), CONFIRM_DELETE));
	}

	@Override
	public void confirmResult(boolean yes, int id) {
		if (id == CONFIRM_DELETE) {
			if (yes && pendingDelete != null) Switcher.store().remove(pendingDelete);
			pendingDelete = null;
			client.setScreen(this);
		}
	}

	@Override
	protected void keyPressed(char c, int key) {
		if (key == 1) client.setScreen(parent); // ESC
	}
}
