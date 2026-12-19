"""Przenosi uklad gornego paska (TopBar) z 1.21.8 na inne wersje 1.19.4+.

Podmienia blok ScreenEvents.AFTER_INIT w SwitcherMod.java na wersje, ktora:
- dodaje nasze przyciski w poznej fazie (po innych modach),
- omija przyciski innych modow i tytul ekranu (TopBar.layout).
Zachowuje to, co rozni wersje: wywolanie hideDefaultButton, setScreen vs gui.setScreen,
Screens.getButtons vs getWidgets, ResourceLocation vs Identifier.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
REF = ROOT / "versions" / "1.21.8" / "src/main/java/pl/apzzy/switcher/mc/TopBar.java"

BLOCK = """		ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
		ScreenEvents.AFTER_INIT.register(LATE, (mc, screen, w, h) -> {
			boolean title = screen instanceof TitleScreen;
			boolean multiplayer = screen instanceof JoinMultiplayerScreen;
			if (!title && !multiplayer) return;
@HIDE@
			List<AbstractWidget> widgets = Screens.@GET@(screen);
			List<AbstractWidget> others = new ArrayList<>(widgets);
			List<TopBar.Slot> slots = new ArrayList<>();

			String nick = mc.getUser().getName();
			Button accounts = Button.builder(Component.literal("Konta: " + nick),
					b -> mc.@SET@(new AccountsScreen(screen))).bounds(5, 5, 130, 20)
					.tooltip(Tooltip.create(Component.literal("Konta"))).build();
			slots.add(new TopBar.Slot(accounts, Component.literal("Konta: " + nick), Component.literal(nick), false));

			if (multiplayer && ViaBridge.available()) {
				String v = ViaBridge.targetName();
				Button version = Button.builder(Component.literal("Wersja: " + v),
						b -> mc.@SET@(new VersionScreen(screen))).bounds(w - 135, 5, 130, 20)
						.tooltip(Tooltip.create(Component.literal("Wersja serwera"))).build();
				slots.add(new TopBar.Slot(version, Component.literal("Wersja: " + v), Component.literal(v), true));
			}

			TopBar.layout(w, mc.font, multiplayer ? screen.getTitle() : null, multiplayer ? 20 : -1, others, slots);
			for (TopBar.Slot s : slots) widgets.add(s.button());
		});
"""

IMPORTS = [
    "java.util.ArrayList",
    "java.util.List",
    "net.fabricmc.fabric.api.event.Event",
    "net.minecraft.client.gui.components.AbstractWidget",
    "net.minecraft.client.gui.components.Button",
    "net.minecraft.client.gui.components.Tooltip",
]


def find_block(src: str):
    """Zwraca (start, koniec) bloku 'ScreenEvents.AFTER_INIT.register(...)' z dopasowanymi nawiasami."""
    i = src.index("\t\tScreenEvents.AFTER_INIT.register(")
    j = src.index("(", src.index("register", i))
    depth = 0
    for k in range(j, len(src)):
        if src[k] == "(":
            depth += 1
        elif src[k] == ")":
            depth -= 1
            if depth == 0:
                end = src.index("\n", k) + 1
                return i, end
    raise ValueError("niedomkniety blok")


def port(version: str) -> None:
    base = ROOT / "versions" / version / "src/main/java/pl/apzzy/switcher/mc"
    sm = base / "SwitcherMod.java"
    src = sm.read_text(encoding="utf-8")
    if "TopBar.layout" in src:
        print(f"= {version}: juz ma TopBar")
        return
    start, end = find_block(src)
    old = src[start:end]

    hide = re.search(r"ViaBridge\.hideDefaultButton\((screen)?\);", old)
    hide_line = f"\t\t\tif (multiplayer) {hide.group(0)}\n" if hide else ""
    get = "getWidgets" if "Screens.getWidgets(" in src else "getButtons"
    setter = "gui.setScreen" if "mc.gui.setScreen(" in old or "minecraft.gui.setScreen(" in src else "setScreen"
    id_cls = "Identifier" if (ROOT / "versions" / version).name.startswith("26") or version == "1.21.11" else "ResourceLocation"

    block = BLOCK.replace("@HIDE@\n", hide_line).replace("@GET@", get).replace("@SET@", setter)
    src = src[:start] + block + src[end:]

    # importy
    imports = IMPORTS + [f"net.minecraft.resources.{id_cls}"]
    for imp in imports:
        if f"import {imp};" not in src:
            src = src.replace("package pl.apzzy.switcher.mc;\n", f"package pl.apzzy.switcher.mc;\n\nimport {imp};", 1)
    # stala LATE
    if "LATE =" not in src:
        src = re.sub(r"(public static final Logger LOGGER = [^\n]+\n)",
                     r"\1\t/** Nasze przyciski dodajemy po wszystkich innych modach, zeby moc ominac ich przyciski. */\n"
                     f"\tprivate static final {id_cls} LATE = {id_cls}.tryParse(\"apzzy-switcher:late\");\n", src, 1)
    sm.write_text(src, encoding="utf-8")
    (base / "TopBar.java").write_text(REF.read_text(encoding="utf-8"), encoding="utf-8")
    print(f"+ {version}: {get}, {setter}, {id_cls}, hide={'tak' if hide else 'nie'}")


if __name__ == "__main__":
    for v in sys.argv[1:]:
        port(v)
