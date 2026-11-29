package pl.apzzy.switcher.mc;

import com.mojang.authlib.minecraft.UserApiService;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.mixin.MinecraftAccessor;

/** Podmiana sesji w dzialajacej grze (MC 1.21.4). */
public final class SessionApplierImpl implements Switcher.SessionApplier {
	@Override
	public void apply(String name, UUID uuid, String accessToken, String xuid, boolean microsoft) {
		Minecraft mc = Minecraft.getInstance();
		MinecraftAccessor acc = (MinecraftAccessor) mc;

		User user = new User(name, uuid, accessToken, Optional.ofNullable(xuid), Optional.empty(),
				microsoft ? User.Type.MSA : User.Type.LEGACY);
		acc.apzzy$setUser(user);

		UserApiService api = UserApiService.OFFLINE;
		if (microsoft) {
			try {
				api = acc.apzzy$getAuthService().createUserApiService(accessToken);
			} catch (Exception e) {
				SwitcherMod.LOGGER.warn("Nie mozna utworzyc UserApiService, czat bedzie niepodpisany", e);
			}
		}
		final UserApiService finalApi = api;
		acc.apzzy$setUserApiService(api);
		acc.apzzy$setUserPropertiesFuture(CompletableFuture.supplyAsync(() -> {
			try {
				return finalApi.fetchProperties();
			} catch (Exception e) {
				return UserApiService.OFFLINE_PROPERTIES;
			}
		}, Util.nonCriticalIoPool()));
		acc.apzzy$setProfileFuture(CompletableFuture.supplyAsync(
				() -> acc.apzzy$getSessionService().fetchProfile(uuid, true), Util.nonCriticalIoPool()));
		acc.apzzy$setProfileKeyPairManager(microsoft
				? ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath())
				: ProfileKeyPairManager.EMPTY_KEY_MANAGER);
		acc.apzzy$setReportingContext(ReportingContext.create(ReportEnvironment.local(), api));

		SwitcherMod.LOGGER.info("Zalogowano jako {} ({})", name, microsoft ? "Microsoft" : "offline");
	}

	@Override
	public void runOnMain(Runnable r) {
		Minecraft.getInstance().execute(r);
	}
}
