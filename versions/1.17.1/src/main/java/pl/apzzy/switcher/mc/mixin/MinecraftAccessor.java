package pl.apzzy.switcher.mc.mixin;

import com.mojang.authlib.minecraft.SocialInteractionsService;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Pola Minecrafta zalezne od zalogowanego konta - podmieniamy je przy zmianie konta (MC 1.17.1). */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Mutable @Accessor("user")
	void apzzy$setUser(User user);

	@Mutable @Accessor("socialInteractionsService")
	void apzzy$setSocialInteractionsService(SocialInteractionsService service);

	@Mutable @Accessor("playerSocialManager")
	void apzzy$setPlayerSocialManager(PlayerSocialManager manager);

	@Accessor("profileProperties")
	PropertyMap apzzy$getProfileProperties();
}
