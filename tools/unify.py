"""Ujednolica metadane wszystkich buildow: nazwa pliku, wersja, ikona, licencja, opis, kontakt.

Uzycie: python tools/unify.py [wersja ...]   (bez argumentow: wszystkie foldery w versions/)
Skrypt jest idempotentny - mozna go puszczac wiele razy.
"""
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
MOD_VERSION = "1.0.2"
DESCRIPTION = ("In-game account switcher (Microsoft premium + offline, no restart) "
               "with built-in server version switching powered by ViaFabricPlus/ViaFabric.")
CONTACT = {
    "homepage": "https://modrinth.com/mod/apzzy-switcher",
    "sources": "https://github.com/ApzzyGzzz/apzzy-switcher",
    "issues": "https://github.com/ApzzyGzzz/apzzy-switcher/issues",
}
HIDE_BEFORE_INIT = (
    "\t\t// przed init(), zeby VFP nie dodal swojego przycisku juz przy pierwszym otwarciu listy serwerow\n"
    "\t\tScreenEvents.BEFORE_INIT.register((mc, screen, w, h) -> {\n"
    "\t\t\tif (screen instanceof JoinMultiplayerScreen) ViaBridge.hideDefaultButton();\n"
    "\t\t});\n"
)


def unify(folder: pathlib.Path) -> None:
    name = folder.name
    # build.gradle: nazwa pliku, wspolne zasoby (ikona), licencja w jarze
    bg = folder / "build.gradle"
    s = bg.read_text(encoding="utf-8")
    s = s.replace('archivesName = "apzzy-switcher-mc${project.minecraft_version}"', 'archivesName = "apzzy-switcher"')
    if "common/resources" not in s:
        s += "\n// wspolne zasoby (ikona) i licencja\nsourceSets.main.resources.srcDir '../../common/resources'\njar { from('../../LICENSE') { rename { 'LICENSE_apzzy-switcher' } } }\n"
    bg.write_text(s, encoding="utf-8", newline="\n")

    # gradle.properties: wersja moda z dopiskiem wersji MC
    gp = folder / "gradle.properties"
    p = gp.read_text(encoding="utf-8")
    p = re.sub(r"(?m)^version=.*$", f"version={MOD_VERSION}+mc{name}", p)
    gp.write_text(p, encoding="utf-8", newline="\n")

    # fabric.mod.json
    fj = folder / "src/main/resources/fabric.mod.json"
    data = json.loads(fj.read_text(encoding="utf-8"))
    data["description"] = DESCRIPTION
    data["icon"] = "assets/apzzy-switcher/icon.png"
    data["contact"] = CONTACT
    data["authors"] = ["apzzy"]
    data["license"] = "GPL-3.0-or-later"
    order = ["schemaVersion", "id", "version", "name", "description", "authors", "contact", "license", "icon", "environment"]
    data = {k: data[k] for k in order if k in data} | {k: v for k, v in data.items() if k not in order}
    fj.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")

    # poprawka z portow 1.21.x: chowaj przycisk VFP przed init (tylko wersje z Fabric API ScreenEvents i bez tej poprawki)
    sm = folder / "src/main/java/pl/apzzy/switcher/mc/SwitcherMod.java"
    if sm.exists():
        j = sm.read_text(encoding="utf-8")
        if "BEFORE_INIT" not in j and "ScreenEvents.AFTER_INIT.register" in j and "ViaBridge.hideDefaultButton();" in j:
            j = j.replace("\t\tScreenEvents.AFTER_INIT.register", HIDE_BEFORE_INIT + "\t\tScreenEvents.AFTER_INIT.register", 1)
            sm.write_text(j, encoding="utf-8", newline="\n")
            print(f"  {name}: dodano BEFORE_INIT")
    print(f"ok {name}")


if __name__ == "__main__":
    names = sys.argv[1:] or sorted(d.name for d in (ROOT / "versions").iterdir() if d.is_dir())
    for n in names:
        unify(ROOT / "versions" / n)
