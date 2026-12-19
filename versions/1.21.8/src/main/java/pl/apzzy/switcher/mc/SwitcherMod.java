package pl.apzzy.switcher.mc;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.apzzy.switcher.core.Switcher;
import pl.apzzy.switcher.mc.gui.AccountsScreen;
import pl.apzzy.switcher.mc.gui.VersionScreen;

public final class SwitcherMod implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("apzzy-switcher");
	/** Nasze przyciski dodajemy po wszystkich innych modach, zeby moc ominac ich przyciski. */
	private static final ResourceLocation LATE = ResourceLocation.fromNamespaceAndPath("apzzy-switcher", "late");

	@Override
	public void onInitializeClient() {
		Switcher.init(FabricLoader.getInstance().getConfigDir().toFile(), new SessionApplierImpl());
		SelfTest.register();

		// przed init(), zeby VFP nie dodal swojego przycisku juz przy pierwszym otwarciu listy serwerow
		ScreenEvents.BEFORE_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof JoinMultiplayerScreen) ViaBridge.hideDefaultButton();
		});
		ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
		ScreenEvents.AFTER_INIT.register(LATE, (mc, screen, w, h) -> {
			boolean title = screen instanceof TitleScreen;
			boolean multiplayer = screen instanceof JoinMultiplayerScreen;
			if (!title && !multiplayer) return;
			if (multiplayer) ViaBridge.hideDefaultButton();

			List<AbstractWidget> widgets = Screens.getButtons(screen);
			List<AbstractWidget> others = new ArrayList<>(widgets);
			List<TopBar.Slot> slots = new ArrayList<>();

			String nick = mc.getUser().getName();
			Button accounts = Button.builder(Component.literal("Konta: " + nick),
					b -> mc.setScreen(new AccountsScreen(screen))).bounds(5, 5, 130, 20)
					.tooltip(Tooltip.create(Component.literal("Konta"))).build();
			slots.add(new TopBar.Slot(accounts, Component.literal("Konta: " + nick), Component.literal(nick), false));

			if (multiplayer && ViaBridge.available()) {
				String v = ViaBridge.targetName();
				Button version = Button.builder(Component.literal("Wersja: " + v),
						b -> mc.setScreen(new VersionScreen(screen))).bounds(w - 135, 5, 130, 20)
						.tooltip(Tooltip.create(Component.literal("Wersja serwera"))).build();
				slots.add(new TopBar.Slot(version, Component.literal("Wersja: " + v), Component.literal(v), true));
			}

			TopBar.layout(w, mc.font, multiplayer ? screen.getTitle() : null, multiplayer ? 20 : -1, others, slots);
			for (TopBar.Slot s : slots) widgets.add(s.button());
		});
	}

	static Button accountsButton(Minecraft mc, Screen parent, int x, int y) {
		return Button.builder(Component.literal("Konta: " + mc.getUser().getName()),
				b -> mc.setScreen(new AccountsScreen(parent))).bounds(x, y, 130, 20).build();
	}
}
