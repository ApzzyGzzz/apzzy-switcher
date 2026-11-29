package pl.apzzy.switcher.mc.mixin;

import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.apzzy.switcher.mc.ActionButton;
import pl.apzzy.switcher.mc.SwitcherMod;

/** Dodaje nasze przyciski do ekranu tytulowego/multiplayer i obsluguje klikniecia ActionButton. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
	@Shadow protected List<ButtonWidget> buttons;
	@Shadow protected MinecraftClient client;

	@Inject(method = "init(Lnet/minecraft/client/MinecraftClient;II)V", at = @At("TAIL"))
	private void apzzy$afterInit(MinecraftClient mc, int w, int h, CallbackInfo ci) {
		SwitcherMod.afterInit((Screen) (Object) this, buttons, w, h);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void apzzy$mouseClicked(int mx, int my, int button, CallbackInfo ci) {
		if (button != 0) return;
		for (ButtonWidget b : buttons) {
			if (b instanceof ActionButton && b.isMouseOver(client, mx, my)) {
				b.playDownSound(client.getSoundManager());
				((ActionButton) b).run();
				ci.cancel();
				return;
			}
		}
	}
}
