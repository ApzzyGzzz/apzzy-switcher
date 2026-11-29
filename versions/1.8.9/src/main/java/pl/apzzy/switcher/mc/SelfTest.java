package pl.apzzy.switcher.mc;

import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.util.ScreenshotUtils;
import pl.apzzy.switcher.core.Account;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.gui.AccountsScreen;
import pl.apzzy.switcher.mc.gui.VersionScreen;

/** Tylko do testow (-Dapzzy.selftest=true): klika po naszych ekranach i robi zrzuty. */
final class SelfTest {
	private static final boolean ENABLED = Boolean.getBoolean("apzzy.selftest");
	private static int tick = -1;

	static void tick(final MinecraftClient mc) {
		if (!ENABLED) return;
		if (tick < 0) {
			if (mc.currentScreen instanceof TitleScreen) tick = 0;
			return;
		}
		tick++;
		switch (tick) {
			case 40: shot(mc, "1-title"); break;
			case 50: {
				Account a = Account.offline("ApzzyTest");
				Switcher.store().addOrReplace(a);
				Switcher.login(a, (acc, err) -> log(mc, "login: user=" + mc.getSession().getUsername() + " uuid=" + mc.getSession().getUuid() + " err=" + err));
				mc.setScreen(new AccountsScreen(new TitleScreen()));
				break;
			}
			case 70: shot(mc, "2-accounts"); break;
			case 80: mc.setScreen(new MultiplayerScreen(new TitleScreen())); break;
			case 100: shot(mc, "3-multiplayer"); break;
			case 110: mc.setScreen(new VersionScreen(mc.currentScreen)); break;
			case 130: shot(mc, "4-versions"); break;
			case 140: {
				List<ProtocolVersion> v = ViaBridge.versions();
				StringBuilder sb = new StringBuilder();
				for (ProtocolVersion p : v) sb.append(p.getName()).append(", ");
				log(mc, "via=" + ViaBridge.available() + " versions=" + v.size() + " target=" + ViaBridge.targetName() + " list=" + sb);
				log(mc, "done");
				break;
			}
			case 160: mc.scheduleStop(); break;
			default: break;
		}
	}

	private static void shot(MinecraftClient mc, String name) {
		ScreenshotUtils.saveScreenshot(mc.runDirectory, "selftest-" + name + ".png", mc.width, mc.height, mc.getFramebuffer());
		log(mc, "screenshot " + name);
	}

	/** Log4j w dev 1.8.9/1.12.2 gubi wpisy (stary log4j vs config Loom), wiec piszemy tez do pliku. */
	private static void log(MinecraftClient mc, String msg) {
		SwitcherMod.LOGGER.info("SELFTEST " + msg);
		System.out.println("SELFTEST " + msg);
		try {
			java.nio.file.Files.write(new java.io.File(mc.runDirectory, "apzzy-selftest.log").toPath(),
					("SELFTEST " + msg + System.lineSeparator()).getBytes(java.nio.charset.StandardCharsets.UTF_8),
					java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
		} catch (java.io.IOException ignored) {
		}
	}

	private SelfTest() {}
}
