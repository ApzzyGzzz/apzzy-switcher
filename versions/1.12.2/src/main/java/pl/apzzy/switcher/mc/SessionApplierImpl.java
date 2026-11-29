package pl.apzzy.switcher.mc;

import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Session;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.mixin.MinecraftClientAccessor;

/**
 * Podmiana sesji w dzialajacej grze (MC 1.12.2). Session(nick, uuid bez myslnikow, token, typ).
 * 1.12.2 zna tylko typy "legacy" i "mojang" - konto Microsoft dziala jako "mojang"
 * (serwer sprawdza tylko token przez sessionserver, a ten akceptuje tokeny MSA).
 */
public final class SessionApplierImpl implements Switcher.SessionApplier {
	@Override
	public void apply(String name, UUID uuid, String accessToken, String xuid, boolean microsoft) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Session session = new Session(name, uuid.toString().replace("-", ""), accessToken, microsoft ? "mojang" : "legacy");
		MinecraftClientAccessor acc = (MinecraftClientAccessor) mc;
		acc.apzzy$setSession(session);
		acc.apzzy$getSessionPropertyMap().clear(); // wypelni sie ponownie dla nowego konta
		SwitcherMod.LOGGER.info("Zalogowano jako {} ({})", name, microsoft ? "Microsoft" : "offline");
	}

	@Override
	public void runOnMain(Runnable r) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.isOnThread()) r.run();
		else mc.submit(r);
	}
}
