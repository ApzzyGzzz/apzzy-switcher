package pl.apzzy.switcher.mc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Uklada nasze przyciski na gornym pasku ekranu tak, zeby nie zaslanialy przyciskow
 * innych modow (np. proxy) ani tytulu ekranu. Gdy brakuje miejsca, przyciski sie zwezaja
 * i dostaja krotszy napis.
 */
public final class TopBar {
	private static final int Y = 5, H = 20, MARGIN = 5, GAP = 4;
	private static final int FULL = 130, MIN = 60, SHORT_BELOW = 120;

	/** Jeden nasz przycisk: preferowana strona i dwie wersje napisu. */
	public record Slot(Button button, Component label, Component shortLabel, boolean right) {}

	/**
	 * @param others  widgety ekranu, ktore NIE sa nasze
	 * @param titleY  y tytulu rysowanego na srodku (albo -1, gdy go nie ma)
	 */
	public static void layout(int screenWidth, Font font, Component title, int titleY,
			List<? extends AbstractWidget> others, List<Slot> slots) {
		List<int[]> blocked = new ArrayList<>();
		for (AbstractWidget w : others) {
			if (!w.visible || w.getWidth() <= 0) continue;
			if (w.getY() < Y + H && w.getY() + w.getHeight() > Y) {
				blocked.add(new int[]{w.getX() - GAP, w.getX() + w.getWidth() + GAP});
			}
		}
		if (title != null && titleY >= 0 && titleY < Y + H) {
			int tw = font.width(title);
			blocked.add(new int[]{(screenWidth - tw) / 2 - GAP, (screenWidth + tw) / 2 + GAP});
		}

		// najpierw pelna szerokosc, potem coraz wezsze, az wszystkie sie zmieszcza
		for (int width = FULL; width >= MIN; width -= 10) {
			int[][] placed = tryPlace(screenWidth, blocked, slots, width);
			if (placed != null) {
				apply(slots, placed);
				return;
			}
		}
		// brak miejsca na gornym pasku: zostaw domyslne pozycje (jak przed ta poprawka)
	}

	private static int[][] tryPlace(int screenWidth, List<int[]> blocked, List<Slot> slots, int width) {
		List<int[]> free = new ArrayList<>();
		free.add(new int[]{MARGIN, screenWidth - MARGIN});
		for (int[] b : blocked) free = subtract(free, b[0], b[1]);
		int[][] out = new int[slots.size()][];
		for (int i = 0; i < slots.size(); i++) {
			int[] chosen = null;
			for (int[] f : free) {
				if (f[1] - f[0] < width) continue;
				if (!slots.get(i).right()) { chosen = f; break; } // lewa strona: pierwsza wolna luka
				chosen = f;                                        // prawa strona: ostatnia wolna luka
			}
			if (chosen == null) return null;
			int x = slots.get(i).right() ? chosen[1] - width : chosen[0];
			out[i] = new int[]{x, width};
			free = subtract(free, x - GAP, x + width + GAP);
		}
		return out;
	}

	private static List<int[]> subtract(List<int[]> free, int from, int to) {
		List<int[]> out = new ArrayList<>();
		for (int[] f : free) {
			if (to <= f[0] || from >= f[1]) { out.add(f); continue; }
			if (from > f[0]) out.add(new int[]{f[0], from});
			if (to < f[1]) out.add(new int[]{to, f[1]});
		}
		return out;
	}

	private static void apply(List<Slot> slots, int[][] placed) {
		for (int i = 0; i < slots.size(); i++) {
			Slot s = slots.get(i);
			s.button().setX(placed[i][0]);
			s.button().setY(Y);
			s.button().setWidth(placed[i][1]);
			s.button().setMessage(placed[i][1] < SHORT_BELOW ? s.shortLabel() : s.label());
		}
	}

	private TopBar() {}
}
