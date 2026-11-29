package pl.apzzy.switcher.mc.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;

/**
 * Wspolna baza naszych ekranow dla starszych MC: brak StringWidget i Button.builder,
 * wiec napisy rysujemy w render(), a przyciski tworzymy konstruktorem.
 */
abstract class BaseScreen extends Screen {
	private static final class Label {
		final String text;
		final int x, y, color;

		Label(String text, int x, int y, int color) {
			this.text = text;
			this.x = x;
			this.y = y;
			this.color = color;
		}
	}

	private final List<Label> labels = new ArrayList<>();

	BaseScreen(String title) {
		super(lit(title));
	}

	static Component lit(String s) {
		return new TextComponent(s);
	}

	@Override
	protected final void init() {
		labels.clear();
		build();
	}

	/** Odpowiednik init() - budowa widgetow. */
	protected abstract void build();

	/** Przebudowa ekranu (odpowiednik rebuildWidgets()). */
	protected void rebuild() {
		init(minecraft, width, height);
	}

	protected void label(String text, int y, int color) {
		labelAt(text, -1, y, color);
	}

	/** Napis wysrodkowany na x (-1 = srodek ekranu). */
	protected void labelAt(String text, int x, int y, int color) {
		if (text != null && !text.isEmpty()) labels.add(new Label(text, x, y, color));
	}

	protected Button button(String text, int x, int y, int w, int h, Button.OnPress onPress) {
		return add(new Button(x, y, w, h, lit(text), onPress));
	}

	protected <T extends AbstractWidget> T add(T widget) {
		return addRenderableWidget(widget);
	}

	@Override
	public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
		renderBackground(pose);
		super.render(pose, mouseX, mouseY, delta);
		for (Label l : labels) drawCenteredString(pose, font, l.text, l.x < 0 ? width / 2 : l.x, l.y + 1, l.color);
	}
}
