package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.SessionApplierImpl;

/** Lista kont: klik = zaloguj (bez restartu gry), strzalki = kolejnosc, X = usun. */
public final class AccountsScreen extends BaseScreen {
	private static final int PER_PAGE = 6;
	private final Screen parent;
	private int page;
	private String status = "";
	private boolean busy;

	public AccountsScreen(Screen parent) {
		super(T.t("apzzy.accounts"));
		this.parent = parent;
	}

	@Override
	protected void build() {
		List<Account> list = Switcher.store().all();
		int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
		page = Math.min(page, pages - 1);
		int cx = width / 2;

		label(T.t("apzzy.accounts.title", minecraft.getUser().getName()), 12, 0xFFFFFF);
		if (!status.isEmpty()) label(status, 26, 0xFFAA55);

		int y = 42;
		String currentUuid = SessionApplierImpl.currentUuid();
		for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
			final Account a = list.get(i);
			boolean current = a.name.equals(minecraft.getUser().getName()) && a.uuid.equalsIgnoreCase(currentUuid);
			String label = (current ? "> " : "") + a.name + (a.isMicrosoft() ? T.t("apzzy.tag.microsoft") : T.t("apzzy.tag.offline"));
			Button main = button(label, cx - 130, y, 196, 20, b -> login(a));
			main.active = !busy;
			button("↑", cx + 70, y, 20, 20, b -> { Switcher.store().move(a, -1); rebuild(); });
			button("↓", cx + 92, y, 20, 20, b -> { Switcher.store().move(a, 1); rebuild(); });
			button("X", cx + 114, y, 20, 20, b -> confirmDelete(a));
			y += 24;
		}
		if (list.isEmpty()) label(T.t("apzzy.accounts.empty"), 90, 0xAAAAAA);

		int by = height - 52;
		Button prev = button("<", cx - 130, by, 20, 20, b -> { page--; rebuild(); });
		prev.active = page > 0;
		labelAt((page + 1) + "/" + pages, cx - 88, by + 5, 0xFFFFFF);
		Button next = button(">", cx - 66, by, 20, 20, b -> { page++; rebuild(); });
		next.active = page < pages - 1;
		button(T.t("apzzy.accounts.add_microsoft"), cx - 42, by, 120, 20, b -> minecraft.setScreen(new MicrosoftLoginScreen(this)));
		button(T.t("apzzy.accounts.add_offline"), cx + 80, by, 54, 20, b -> minecraft.setScreen(new OfflineScreen(this)));
		button(T.t("apzzy.done"), cx - 100, height - 28, 200, 20, b -> onClose());
	}

	void setStatus(String s) {
		status = s == null ? "" : s;
		if (minecraft != null) rebuild();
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
		}, lit(T.t("apzzy.accounts.delete", a.name)), lit(T.t("apzzy.accounts.delete.warning"))));
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
