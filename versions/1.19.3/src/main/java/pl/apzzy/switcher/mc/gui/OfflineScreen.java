package pl.apzzy.switcher.mc.gui;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.Switcher;

/** Dodanie konta non-premium (offline) - wystarczy nick. */
public final class OfflineScreen extends BaseScreen {
	private final AccountsScreen parent;
	private EditBox nameBox;
	private Button addButton;

	public OfflineScreen(AccountsScreen parent) {
		super("Konto offline");
		this.parent = parent;
	}

	@Override
	protected void build() {
		int cx = width / 2;
		label("Nick konta offline (non-premium):", height / 2 - 40, 0xFFFFFF);
		String old = nameBox == null ? "" : nameBox.getValue();
		nameBox = new EditBox(font, cx - 100, height / 2 - 24, 200, 20, lit("Nick"));
		nameBox.setMaxLength(16);
		nameBox.setValue(old);
		nameBox.setResponder(s -> updateButton());
		add(nameBox);
		addButton = button("Dodaj i zaloguj", cx - 100, height / 2 + 4, 98, 20, b -> add());
		button("Anuluj", cx + 2, height / 2 + 4, 98, 20, b -> onClose());
		setFocused(nameBox);
		nameBox.setFocus(true);
		updateButton();
	}

	@Override
	public void tick() {
		if (nameBox != null) nameBox.tick();
	}

	private void updateButton() {
		if (addButton != null) addButton.active = Account.isValidName(nameBox.getValue());
	}

	private void add() {
		String name = nameBox.getValue().trim();
		if (!Account.isValidName(name)) return;
		Account a = Account.offline(name);
		Switcher.store().addOrReplace(a);
		Switcher.login(a, (acc, err) -> parent.setStatus(err == null ? "Zalogowano jako " + acc.name + " (offline)" : "Blad: " + err));
		minecraft.setScreen(parent);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
