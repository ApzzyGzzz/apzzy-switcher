package pl.apzzy.switcher.mc;

import net.minecraft.client.gui.widget.ButtonWidget;

/** Przycisk z akcja (lambda) - klikniecia obsluguje ScreenMixin, wiec dziala na kazdym ekranie. */
public class ActionButton extends ButtonWidget {
	public static final int ID = 0x41505A; // nieuzywane przez vanilla
	private final Runnable action;

	public ActionButton(int x, int y, int w, int h, String text, Runnable action) {
		super(ID, x, y, w, h, text);
		this.action = action;
	}

	public ActionButton active(boolean a) {
		this.active = a;
		return this;
	}

	public void run() {
		if (action != null) action.run();
	}
}
