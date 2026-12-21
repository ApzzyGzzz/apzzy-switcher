package pl.apzzy.switcher.mc.mixin;

import com.viaversion.viabackwards.ViaBackwards;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ViaFabric legacy uruchamia dodatki (ViaBackwards, ViaRewind) w kolejnosci zaleznej od ladowania modow.
 * ViaRewind potrzebuje gotowego ViaBackwards - gdy wystartuje pierwszy, gra crashuje (NPE w
 * BackwardsProtocolLogger). Uruchamiamy wiec ViaBackwards tuz przed ViaRewind, jesli jeszcze nie dzialal.
 */
@Pseudo
@Mixin(targets = "com.viaversion.viarewind.ViaFabricAddon", remap = false)
public abstract class ViaRewindAddonMixin {
	@Inject(method = "run", at = @At("HEAD"), remap = false)
	private void apzzy$initBackwardsFirst(CallbackInfo ci) {
		if (ViaBackwards.getPlatform() == null) {
			new com.viaversion.viabackwards.ViaFabricAddon().run();
		}
	}
}
