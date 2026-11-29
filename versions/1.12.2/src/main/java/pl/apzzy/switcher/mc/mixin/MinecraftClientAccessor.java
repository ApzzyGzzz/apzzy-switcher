package pl.apzzy.switcher.mc.mixin;

import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Session;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** MinecraftClient.session jest final - podmieniamy go przy zmianie konta. */
@Mixin(MinecraftClient.class)
public interface MinecraftClientAccessor {
	@Mutable @Accessor("session")
	void apzzy$setSession(Session session);

	/** Wlasciwosci profilu (skin) poprzedniego konta - czyscimy przy zmianie konta. */
	@Accessor("sessionPropertyMap")
	PropertyMap apzzy$getSessionPropertyMap();
}
