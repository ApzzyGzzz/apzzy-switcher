package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import java.net.URI;
import net.minecraft.Util;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.MicrosoftAuth;
import pl.apzzy.switcher.core.Switcher;

/**
 * Logowanie premium: pokazujemy kod, gracz wpisuje go na microsoft.com/link
 * w przegladarce, a gra sama konczy logowanie - bez restartu.
 */
public final class MicrosoftLoginScreen extends BaseScreen {
	private final AccountsScreen parent;
	private volatile boolean cancelled;
	private volatile String line1 = T.t("apzzy.microsoft.fetching");
	private volatile String line2 = "";
	private volatile String link;
	private volatile String code;

	public MicrosoftLoginScreen(AccountsScreen parent) {
		super(T.t("apzzy.microsoft.title"));
		this.parent = parent;
	}

	@Override
	protected void build() {
		start();
		int cx = width / 2, cy = height / 2;
		label(line1, cy - 50, 0xFFFFFF);
		label(line2, cy - 36, 0xAAAAAA);
		if (code != null) label(code, cy - 16, 0xFFFF55);
		if (link != null) {
			button(T.t("apzzy.microsoft.open"), cx - 100, cy + 4, 200, 20, b -> openLink());
			button(T.t("apzzy.microsoft.copy"), cx - 100, cy + 28, 200, 20, b -> minecraft.keyboardHandler.setClipboard(code));
		}
		button(T.t("apzzy.cancel"), cx - 100, cy + 56, 200, 20, b -> onClose());
	}

	private boolean started;

	private void start() {
		if (started) return;
		started = true;
		Switcher.async(() -> {
			try {
				MicrosoftAuth.DeviceCode dc = MicrosoftAuth.requestDeviceCode();
				code = dc.userCode;
				link = dc.verificationUri;
				line1 = T.t("apzzy.microsoft.enter_code", dc.verificationUri);
				line2 = T.t("apzzy.microsoft.copied");
				minecraft.execute(() -> {
					minecraft.keyboardHandler.setClipboard(dc.userCode);
					openLink();
					refresh();
				});
				Account acc = MicrosoftAuth.pollAndLogin(dc, () -> cancelled);
				minecraft.execute(() -> {
					Switcher.store().addOrReplace(acc);
					Switcher.login(acc, (a, err) -> parent.setStatus(err == null ? T.t("apzzy.status.logged_in_microsoft", a.name) : T.t("apzzy.status.error", T.err(err))));
					minecraft.setScreen(parent);
				});
			} catch (InterruptedException ignored) {
				// gracz anulowal
			} catch (Exception e) {
				if (cancelled) return;
				line1 = T.t("apzzy.microsoft.failed");
				line2 = T.err(e.getMessage() == null ? e.toString() : e.getMessage());
				code = null;
				link = null;
				minecraft.execute(this::refresh);
			}
		});
	}

	private void refresh() {
		if (minecraft.screen == this) rebuild();
	}

	private void openLink() {
		if (link == null) return;
		try {
			Util.getPlatform().openUri(URI.create(link + (code != null ? "?otc=" + code : "")));
		} catch (Exception e) {
			line2 = T.t("apzzy.microsoft.open_manually", link);
			refresh();
		}
	}

	@Override
	public void onClose() {
		cancelled = true;
		minecraft.setScreen(parent);
	}
}
