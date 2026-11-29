package pl.apzzy.switcher.mc;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.gui.AccountsScreen;
import pl.apzzy.switcher.mc.gui.VersionScreen;

/** Tylko do testow (-Dapzzy.selftest=true): klika po naszych ekranach i robi zrzuty. */
final class SelfTest {
	private static int tick = -1;

	static void register() {
		if (!Boolean.getBoolean("apzzy.selftest")) return;
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (tick < 0) {
				if (mc.gui.screen() != null && mc.gui.overlay() == null) { tick = 0; mc.gui.setScreen(new TitleScreen()); }
				return;
			}
			tick++;
			switch (tick) {
				case 40 -> shot(mc, "1-title");
				case 50 -> {
					Account a = Account.offline("ApzzyTest");
					Switcher.store().addOrReplace(a);
					Switcher.login(a, (acc, err) -> SwitcherMod.LOGGER.info("SELFTEST login: user={} err={}", mc.getUser().getName(), err));
					mc.gui.setScreen(new AccountsScreen(new TitleScreen()));
				}
				case 70 -> shot(mc, "2-accounts");
				case 80 -> mc.gui.setScreen(new JoinMultiplayerScreen(new TitleScreen()));
				case 100 -> shot(mc, "3-multiplayer");
				case 110 -> mc.gui.setScreen(new VersionScreen(mc.gui.screen()));
				case 130 -> shot(mc, "4-versions");
				case 140 -> {
					SwitcherMod.LOGGER.info("SELFTEST versions={} first={} target={}", ViaBridge.versions().size(), ViaBridge.displayName(ViaBridge.versions().get(0)), ViaBridge.targetName());
					SwitcherMod.LOGGER.info("SELFTEST done");
				}
				default -> {}
			}
		});
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "selftest-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
				c -> SwitcherMod.LOGGER.info("SELFTEST screenshot {}", name));
	}

	private SelfTest() {}
}
