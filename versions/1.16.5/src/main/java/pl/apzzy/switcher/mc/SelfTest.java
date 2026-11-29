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
				if (mc.screen != null && mc.getOverlay() == null) {
					tick = 0;
					mc.setScreen(new TitleScreen());
				}
				return;
			}
			tick++;
			switch (tick) {
				case 40: shot(mc, "1-title"); break;
				case 50: {
					Account a = Account.offline("ApzzyTest");
					Switcher.store().addOrReplace(a);
					Switcher.login(a, (acc, err) -> SwitcherMod.LOGGER.info("SELFTEST login: user={} err={}", mc.getUser().getName(), err));
					mc.setScreen(new AccountsScreen(new TitleScreen()));
					break;
				}
				case 70: shot(mc, "2-accounts"); break;
				case 80: mc.setScreen(new JoinMultiplayerScreen(new TitleScreen())); break;
				case 100: shot(mc, "3-multiplayer"); break;
				case 110: mc.setScreen(new VersionScreen(mc.screen)); break;
				case 130: shot(mc, "4-versions"); break;
				case 140:
					SwitcherMod.LOGGER.info("SELFTEST versions={} first={} second={} last={} target={} via={}", ViaBridge.versions().size(),
							ViaBridge.displayName(ViaBridge.versions().get(0)), ViaBridge.displayName(ViaBridge.versions().get(1)),
							ViaBridge.displayName(ViaBridge.versions().get(ViaBridge.versions().size() - 1)),
							ViaBridge.targetName(), ViaBridge.available());
					SwitcherMod.LOGGER.info("SELFTEST done");
					break;
				default:
					break;
			}
		});
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "selftest-" + name + ".png", mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getMainRenderTarget(),
				c -> SwitcherMod.LOGGER.info("SELFTEST screenshot {}", name));
	}

	private SelfTest() {}
}
