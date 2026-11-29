package pl.apzzy.switcher.mc.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.apzzy.switcher.mc.SwitcherMod;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void apzzy$tick(CallbackInfo ci) {
		SwitcherMod.onTick((MinecraftClient) (Object) this);
	}
}
