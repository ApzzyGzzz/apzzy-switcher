package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.Sys;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.MicrosoftAuth;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.ActionButton;

/**
 * Logowanie premium: pokazujemy kod, gracz wpisuje go na microsoft.com/link
 * w przegladarce, a gra sama konczy logowanie - bez restartu.
 */
public final class MicrosoftLoginScreen extends Screen {
	private final AccountsScreen parent;
	private volatile boolean cancelled;
	private volatile String line1 = T.t("apzzy.microsoft.fetching");
	private volatile String line2 = "";
	private volatile String link;
	private volatile String code;
	private boolean started;

	public MicrosoftLoginScreen(AccountsScreen parent) {
		this.parent = parent;
	}

	@Override
	public void init() {
		start();
		buttons.clear();
		int cx = width / 2, cy = height / 2;
		if (link != null) {
			buttons.add(new ActionButton(cx - 100, cy + 4, 200, 20, T.t("apzzy.microsoft.open"), this::openLink));
			buttons.add(new ActionButton(cx - 100, cy + 28, 200, 20, T.t("apzzy.microsoft.copy"), () -> setClipboard(code)));
		}
		buttons.add(new ActionButton(cx - 100, cy + 56, 200, 20, T.t("apzzy.cancel"), this::close));
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		renderBackground();
		int cx = width / 2, cy = height / 2;
		drawCenteredString(textRenderer, T.t("apzzy.microsoft.title"), cx, 12, 0xFFFFFF);
		String l1 = line1, l2 = line2, c = code;
		if (l1 != null && !l1.isEmpty()) drawCenteredString(textRenderer, l1, cx, cy - 50, 0xFFFFFF);
		if (l2 != null && !l2.isEmpty()) drawCenteredString(textRenderer, l2, cx, cy - 36, 0xAAAAAA);
		if (c != null) drawCenteredString(textRenderer, c, cx, cy - 16, 0xFFFF55);
		super.render(mouseX, mouseY, delta);
	}

	private void start() {
		if (started) return;
		started = true;
		Switcher.async(() -> {
			try {
				final MicrosoftAuth.DeviceCode dc = MicrosoftAuth.requestDeviceCode();
				code = dc.userCode;
				link = dc.verificationUri;
				line1 = T.t("apzzy.microsoft.enter_code", dc.verificationUri);
				line2 = T.t("apzzy.microsoft.copied");
				client.submit(() -> {
					setClipboard(dc.userCode);
					openLink();
					refresh();
				});
				final Account acc = MicrosoftAuth.pollAndLogin(dc, () -> cancelled);
				client.submit(() -> {
					Switcher.store().addOrReplace(acc);
					client.setScreen(parent);
					Switcher.login(acc, (a, err) -> parent.setStatus(err == null ? T.t("apzzy.status.logged_in_microsoft", a.name) : T.t("apzzy.status.error", T.err(err))));
				});
			} catch (InterruptedException ignored) {
				// gracz anulowal
			} catch (Exception e) {
				if (cancelled) return;
				line1 = T.t("apzzy.microsoft.failed");
				line2 = T.err(e.getMessage() == null ? e.toString() : e.getMessage());
				code = null;
				link = null;
				client.submit(this::refresh);
			}
		});
	}

	private void refresh() {
		if (client.currentScreen == this) init();
	}

	private void openLink() {
		if (link == null) return;
		String url = link + (code != null ? "?otc=" + code : "");
		try {
			if (!Sys.openURL(url)) throw new IllegalStateException("openURL");
		} catch (Throwable e) {
			try {
				java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
			} catch (Throwable e2) {
				line2 = T.t("apzzy.microsoft.open_manually", link);
			}
		}
	}

	private void close() {
		cancelled = true;
		client.setScreen(parent);
	}

	@Override
	protected void keyPressed(char c, int key) {
		if (key == 1) close();
	}
}
