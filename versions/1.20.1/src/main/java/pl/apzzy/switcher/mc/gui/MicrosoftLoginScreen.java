package pl.apzzy.switcher.mc.gui;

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
	private volatile String line1 = "Pobieranie kodu z Microsoft...";
	private volatile String line2 = "";
	private volatile String link;
	private volatile String code;

	public MicrosoftLoginScreen(AccountsScreen parent) {
		super(Component.literal("Logowanie Microsoft"));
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
			addRenderableWidget(Button.builder(Component.literal("Otworz strone logowania"), b -> openLink())
					.bounds(cx - 100, cy + 4, 200, 20).build());
			addRenderableWidget(Button.builder(Component.literal("Kopiuj kod"), b -> minecraft.keyboardHandler.setClipboard(code))
					.bounds(cx - 100, cy + 28, 200, 20).build());
		}
		addRenderableWidget(Button.builder(Component.literal("Anuluj"), b -> onClose()).bounds(cx - 100, cy + 56, 200, 20).build());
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
				line1 = "Wejdz na " + dc.verificationUri + " i wpisz kod:";
				line2 = "(kod skopiowany do schowka)";
				minecraft.execute(() -> {
					minecraft.keyboardHandler.setClipboard(dc.userCode);
					openLink();
					refresh();
				});
				Account acc = MicrosoftAuth.pollAndLogin(dc, () -> cancelled);
				minecraft.execute(() -> {
					Switcher.store().addOrReplace(acc);
					Switcher.login(acc, (a, err) -> parent.setStatus(err == null ? "Zalogowano jako " + a.name + " (Microsoft)" : "Blad: " + err));
					minecraft.setScreen(parent);
				});
			} catch (InterruptedException ignored) {
				// gracz anulowal
			} catch (Exception e) {
				if (cancelled) return;
				line1 = "Blad logowania:";
				line2 = e.getMessage() == null ? e.toString() : e.getMessage();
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
			line2 = "Otworz recznie: " + link;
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
