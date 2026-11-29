package pl.apzzy.switcher.mc;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.mixin.MinecraftAccessor;

/** Podmiana sesji w dzialajacej grze (MC 1.19.3). */
public final class SessionApplierImpl implements Switcher.SessionApplier {
	@Override
	public void apply(String name, UUID uuid, String accessToken, String xuid, boolean microsoft) {
		Minecraft mc = Minecraft.getInstance();
		MinecraftAccessor acc = (MinecraftAccessor) mc;

		User user = new User(name, uuid.toString().replace("-", ""), accessToken, Optional.ofNullable(xuid), Optional.empty(),
				microsoft ? User.Type.MSA : User.Type.LEGACY);
		acc.apzzy$setUser(user);

		UserApiService api = UserApiService.OFFLINE;
		if (microsoft) {
			try {
				api = new YggdrasilAuthenticationService(mc.getProxy()).createUserApiService(accessToken);
			} catch (Exception e) {
				SwitcherMod.LOGGER.warn("Nie mozna utworzyc UserApiService", e);
			}
		}
		acc.apzzy$setUserApiService(api);
		acc.apzzy$setPlayerSocialManager(new PlayerSocialManager(mc, api));
		acc.apzzy$setProfileKeyPairManager(ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath()));
		acc.apzzy$setReportingContext(ReportingContext.create(ReportEnvironment.local(), api));
		acc.apzzy$getProfileProperties().clear(); // pobierze sie ponownie dla nowego konta

		SwitcherMod.LOGGER.info("Zalogowano jako {} ({})", name, microsoft ? "Microsoft" : "offline");
	}

	@Override
	public void runOnMain(Runnable r) {
		Minecraft.getInstance().execute(r);
	}

	/** UUID zalogowanego konta (z myslnikami). */
	public static String currentUuid() {
		UUID id = Minecraft.getInstance().getUser().getGameProfile().getId();
		return id == null ? "" : id.toString();
	}
}
