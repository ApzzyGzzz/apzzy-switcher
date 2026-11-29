package pl.apzzy.switcher.mc;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.util.Util;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.mixin.MinecraftAccessor;

/** Podmiana sesji w dzialajacej grze (MC 26.3). */
public final class SessionApplierImpl implements Switcher.SessionApplier {
	@Override
	public void apply(String name, UUID uuid, String accessToken, String xuid, boolean microsoft) {
		Minecraft mc = Minecraft.getInstance();
		MinecraftAccessor acc = (MinecraftAccessor) mc;

		User user = new User(name, uuid, accessToken, Optional.ofNullable(xuid), Optional.empty());
		acc.apzzy$setUser(user);

		UserApiService api = UserApiService.OFFLINE;
		if (microsoft) {
			try {
				api = MinecraftServicesDiscoveryService.create(acc.apzzy$getProxy(), true).createUserApiService(accessToken);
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
				() -> mc.services().sessionService().fetchProfile(uuid, true), Util.nonCriticalIoPool()));
		// klucze do podpisywania czatu (wymagane przez serwery z enforce-secure-profile)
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
