package pl.apzzy.switcher.mc;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.gui.AccountsScreen;
import pl.apzzy.switcher.mc.gui.VersionScreen;

public final class SwitcherMod implements ClientModInitializer {
	public static final Logger LOGGER = LogManager.getLogger("apzzy-switcher");

	@Override
	public void onInitializeClient() {
		Switcher.init(FabricLoader.getInstance().getConfigDir().toFile(), new SessionApplierImpl());
		ViaBridge.hideDefaultButton();
	}

	public static void onTick(MinecraftClient mc) {
		SelfTest.tick(mc);
	}

	/** Wolane po kazdym Screen.init (ScreenMixin). */
	public static void afterInit(final Screen screen, List<ButtonWidget> buttons, int w, int h) {
		final MinecraftClient mc = MinecraftClient.getInstance();
		if (screen instanceof TitleScreen) {
			buttons.add(accountsButton(mc, screen));
		} else if (screen instanceof MultiplayerScreen) {
			ViaBridge.hideButtons(buttons);
			buttons.add(accountsButton(mc, screen));
			if (ViaBridge.available()) {
				buttons.add(new ActionButton(w - 135, 5, 130, 20, T.t("apzzy.button.version", ViaBridge.targetName()),
						() -> mc.setScreen(new VersionScreen(screen))));
			}
		}
	}

	private static ButtonWidget accountsButton(final MinecraftClient mc, final Screen parent) {
		return new ActionButton(5, 5, 130, 20, T.t("apzzy.button.accounts", mc.getSession().getUsername()),
				() -> mc.setScreen(new AccountsScreen(parent)));
	}
}
