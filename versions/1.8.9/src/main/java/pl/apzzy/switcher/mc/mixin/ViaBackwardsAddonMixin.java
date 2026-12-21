package pl.apzzy.switcher.mc.mixin;

import com.viaversion.viabackwards.ViaBackwards;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pomija drugie uruchomienie ViaBackwards, gdy ViaRewindAddonMixin uruchomil go juz wczesniej. */
@Pseudo
@Mixin(targets = "com.viaversion.viabackwards.ViaFabricAddon", remap = false)
public abstract class ViaBackwardsAddonMixin {
	@Inject(method = "run", at = @At("HEAD"), cancellable = true, remap = false)
	private void apzzy$skipIfAlreadyRunning(CallbackInfo ci) {
		if (ViaBackwards.getPlatform() != null) ci.cancel();
	}
}
