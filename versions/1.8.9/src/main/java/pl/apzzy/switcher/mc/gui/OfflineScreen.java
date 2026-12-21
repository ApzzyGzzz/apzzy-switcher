package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.input.Keyboard;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.ActionButton;

/** Dodanie konta non-premium (offline) - wystarczy nick. */
public final class OfflineScreen extends Screen {
	private final AccountsScreen parent;
	private TextFieldWidget nameBox;
	private ActionButton addButton;

	public OfflineScreen(AccountsScreen parent) {
		this.parent = parent;
	}

	@Override
	public void init() {
		Keyboard.enableRepeatEvents(true);
		buttons.clear();
		int cx = width / 2;
		String old = nameBox == null ? "" : nameBox.getText();
		nameBox = new TextFieldWidget(0, textRenderer, cx - 100, height / 2 - 24, 200, 20);
		nameBox.setMaxLength(16);
		nameBox.setText(old);
		nameBox.setFocused(true);
		addButton = new ActionButton(cx - 100, height / 2 + 4, 98, 20, T.t("apzzy.offline.add"), this::add);
		buttons.add(addButton);
		buttons.add(new ActionButton(cx + 2, height / 2 + 4, 98, 20, T.t("apzzy.cancel"), () -> client.setScreen(parent)));
		updateButton();
	}

	@Override
	public void removed() {
		Keyboard.enableRepeatEvents(false);
	}

	@Override
	public void tick() {
		nameBox.tick();
	}

	private void updateButton() {
		addButton.active = Account.isValidName(nameBox.getText().trim());
	}

	@Override
	protected void keyPressed(char c, int key) {
		if (key == 1) { client.setScreen(parent); return; }
		if ((key == 28 || key == 156) && addButton.active) { add(); return; } // Enter
		nameBox.keyPressed(c, key);
		updateButton();
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) {
		super.mouseClicked(mx, my, button);
		nameBox.mouseClicked(mx, my, button);
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		renderBackground();
		drawCenteredString(textRenderer, T.t("apzzy.offline.prompt"), width / 2, height / 2 - 40, 0xFFFFFF);
		nameBox.render();
		super.render(mouseX, mouseY, delta);
	}

	private void add() {
		String name = nameBox.getText().trim();
		if (!Account.isValidName(name)) return;
		Account a = Account.offline(name);
		Switcher.store().addOrReplace(a);
		client.setScreen(parent);
		Switcher.login(a, (acc, err) -> parent.setStatus(err == null ? T.t("apzzy.status.logged_in_offline", acc.name) : T.t("apzzy.status.error", T.err(err))));
	}
}
