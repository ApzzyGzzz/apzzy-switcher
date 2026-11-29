package pl.apzzy.switcher.mc.mixin;

import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Pola Minecrafta zalezne od zalogowanego konta - podmieniamy je przy zmianie konta (MC 1.19.4, authlib 4: bez profileFuture/userPropertiesFuture). */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Mutable @Accessor("user")
	void apzzy$setUser(User user);

	@Mutable @Accessor("userApiService")
	void apzzy$setUserApiService(UserApiService service);

	@Mutable @Accessor("profileKeyPairManager")
	void apzzy$setProfileKeyPairManager(ProfileKeyPairManager manager);

	@Accessor("reportingContext")
	void apzzy$setReportingContext(ReportingContext context);

	/** Cache wlasciwosci profilu (skin) - czyscimy, getProfileProperties() pobierze je ponownie. */
	@Accessor("profileProperties")
	PropertyMap apzzy$getProfileProperties();

	@Accessor("authenticationService")
	YggdrasilAuthenticationService apzzy$getAuthService();

	@Accessor("minecraftSessionService")
	MinecraftSessionService apzzy$getSessionService();
}
