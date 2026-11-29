package pl.apzzy.switcher.mc.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Pola Minecrafta zalezne od zalogowanego konta - podmieniamy je przy zmianie konta (MC 1.18.2). */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Mutable @Accessor("user")
	void apzzy$setUser(User user);

	@Mutable @Accessor("userApiService")
	void apzzy$setUserApiService(UserApiService service);

	@Mutable @Accessor("playerSocialManager")
	void apzzy$setPlayerSocialManager(PlayerSocialManager manager);

	@Accessor("profileProperties")
	PropertyMap apzzy$getProfileProperties();
}
