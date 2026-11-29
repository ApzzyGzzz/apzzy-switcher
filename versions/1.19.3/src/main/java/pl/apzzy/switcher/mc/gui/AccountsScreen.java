package pl.apzzy.switcher.mc.gui;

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
		super("Konta");
		this.parent = parent;
	}

	@Override
	protected void build() {
		List<Account> list = Switcher.store().all();
		int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
		page = Math.min(page, pages - 1);
		int cx = width / 2;

		label("Konta - zalogowany: " + minecraft.getUser().getName(), 12, 0xFFFFFF);
		if (!status.isEmpty()) label(status, 26, 0xFFAA55);

		int y = 42;
		String currentUuid = SessionApplierImpl.currentUuid();
		for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
			final Account a = list.get(i);
			boolean current = a.name.equals(minecraft.getUser().getName()) && a.uuid.equalsIgnoreCase(currentUuid);
			String label = (current ? "> " : "") + a.name + (a.isMicrosoft() ? "  [Microsoft]" : "  [Offline]");
			Button main = button(label, cx - 130, y, 196, 20, b -> login(a));
			main.active = !busy;
			button("↑", cx + 70, y, 20, 20, b -> { Switcher.store().move(a, -1); rebuild(); });
			button("↓", cx + 92, y, 20, 20, b -> { Switcher.store().move(a, 1); rebuild(); });
			button("X", cx + 114, y, 20, 20, b -> confirmDelete(a));
			y += 24;
		}
		if (list.isEmpty()) label("Brak kont - dodaj konto Microsoft albo offline.", 90, 0xAAAAAA);

		int by = height - 52;
		Button prev = button("<", cx - 130, by, 20, 20, b -> { page--; rebuild(); });
		prev.active = page > 0;
		labelAt((page + 1) + "/" + pages, cx - 88, by + 5, 0xFFFFFF);
		Button next = button(">", cx - 66, by, 20, 20, b -> { page++; rebuild(); });
		next.active = page < pages - 1;
		button("+ Microsoft (premium)", cx - 42, by, 120, 20, b -> minecraft.setScreen(new MicrosoftLoginScreen(this)));
		button("+ Offline", cx + 80, by, 54, 20, b -> minecraft.setScreen(new OfflineScreen(this)));
		button("Gotowe", cx - 100, height - 28, 200, 20, b -> onClose());
	}

	void setStatus(String s) {
		status = s == null ? "" : s;
		if (minecraft != null) rebuild();
	}

	private void login(Account a) {
		busy = true;
		setStatus(a.isMicrosoft() ? "Logowanie na " + a.name + "..." : "");
		Switcher.login(a, (acc, err) -> {
			busy = false;
			setStatus(err == null ? "Zalogowano jako " + acc.name : "Blad: " + err);
		});
	}

	private void confirmDelete(Account a) {
		minecraft.setScreen(new ConfirmScreen(yes -> {
			if (yes) Switcher.store().remove(a);
			minecraft.setScreen(this);
		}, lit("Usunac konto " + a.name + "?"), lit("Tego nie mozna cofnac.")));
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
