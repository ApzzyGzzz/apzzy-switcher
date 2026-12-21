package pl.apzzy.switcher.mc.gui;

import pl.apzzy.switcher.mc.T;
import net.minecraft.Util;
import java.net.URI;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.MicrosoftAuth;
import pl.apzzy.switcher.core.Switcher;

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

	public MicrosoftLoginScreen(AccountsScreen parent) {
		super(Component.literal(T.t("apzzy.microsoft.title")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		start();
		int cx = width / 2, cy = height / 2;
		addCentered(line1, cy - 50, 0xFFFFFFFF);
		addCentered(line2, cy - 36, 0xFFAAAAAA);
		if (code != null) addCentered(code, cy - 16, 0xFFFFFF55);
		if (link != null) {
			addRenderableWidget(Button.builder(Component.literal(T.t("apzzy.microsoft.open")), b -> openLink())
					.bounds(cx - 100, cy + 4, 200, 20).build());
			addRenderableWidget(Button.builder(Component.literal(T.t("apzzy.microsoft.copy")), b -> minecraft.keyboardHandler.setClipboard(code))
					.bounds(cx - 100, cy + 28, 200, 20).build());
		}
		addRenderableWidget(Button.builder(Component.literal(T.t("apzzy.cancel")), b -> onClose()).bounds(cx - 100, cy + 56, 200, 20).build());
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
		if (minecraft.screen == this) rebuildWidgets();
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

	private void addCentered(String text, int y, int color) {
		if (text == null || text.isEmpty()) return;
		Component c = Component.literal(text).withStyle(s -> s.withColor(color & 0xFFFFFF));
		int w = font.width(c);
		addRenderableWidget(new StringWidget((width - w) / 2, y, w, 10, c, font));
	}

	/** W tej wersji MC Screen.render nie rysuje tla sam. */
	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		renderBackground(g);
		super.render(g, mouseX, mouseY, delta);
	}

	@Override
	public void onClose() {
		cancelled = true;
		minecraft.setScreen(parent);
	}
}
