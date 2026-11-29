package pl.apzzy.switcher.mc.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.Switcher;

/** Dodanie konta non-premium (offline) - wystarczy nick. */
public final class OfflineScreen extends Screen {
	private final AccountsScreen parent;
	private EditBox nameBox;
	private Button addButton;

	public OfflineScreen(AccountsScreen parent) {
		super(Component.literal("Konto offline"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int cx = width / 2;
		Component t = Component.literal("Nick konta offline (non-premium):");
		addRenderableWidget(new StringWidget(cx - font.width(t) / 2, height / 2 - 40, font.width(t), 10, t, font));
		nameBox = new EditBox(font, cx - 100, height / 2 - 24, 200, 20, Component.literal("Nick"));
		nameBox.setMaxLength(16);
		nameBox.setResponder(s -> updateButton());
		addRenderableWidget(nameBox);
		addButton = Button.builder(Component.literal("Dodaj i zaloguj"), b -> add()).bounds(cx - 100, height / 2 + 4, 98, 20).build();
		addRenderableWidget(addButton);
		addRenderableWidget(Button.builder(Component.literal("Anuluj"), b -> onClose()).bounds(cx + 2, height / 2 + 4, 98, 20).build());
		setInitialFocus(nameBox);
		updateButton();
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
