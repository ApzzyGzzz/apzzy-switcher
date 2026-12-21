"""Podmienia polskie napisy w GUI na klucze tlumaczen (T.t / T.err) w podanych wersjach.

Uzycie: python tools/i18n_port.py <wersja> ...
Skrypt jest idempotentny. Na koniec wypisuje napisy, ktorych nie umial podmienic.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent

# (wzorzec regex, zamiana) - od najbardziej szczegolowych
RULES = [
    (r'"Konta - zalogowany: " \+ ([\w.()]+\(\))', r'T.t("apzzy.accounts.title", \1)'),
    (r'"  \[Microsoft\]"', 'T.t("apzzy.tag.microsoft")'),
    (r'"  \[Offline\]"', 'T.t("apzzy.tag.offline")'),
    (r'"Logowanie na " \+ (\w+)\.name \+ "\.\.\."', r'T.t("apzzy.status.logging_in", \1.name)'),
    (r'"Zalogowano jako " \+ (\w+)\.name \+ " \(Microsoft\)"', r'T.t("apzzy.status.logged_in_microsoft", \1.name)'),
    (r'"Zalogowano jako " \+ (\w+)\.name \+ " \(offline\)"', r'T.t("apzzy.status.logged_in_offline", \1.name)'),
    (r'"Zalogowano jako " \+ (\w+)\.name', r'T.t("apzzy.status.logged_in", \1.name)'),
    (r'"Blad: " \+ (\w+)', r'T.t("apzzy.status.error", T.err(\1))'),
    (r'"Usunac konto " \+ (\w+)\.name \+ "\?"', r'T.t("apzzy.accounts.delete", \1.name)'),
    (r'"Tego nie mozna cofnac\."', 'T.t("apzzy.accounts.delete.warning")'),
    (r'"Wejdz na " \+ ([\w.]+) \+ " i wpisz kod:"', r'T.t("apzzy.microsoft.enter_code", \1)'),
    (r'"Otworz recznie: " \+ (\w+)', r'T.t("apzzy.microsoft.open_manually", \1)'),
    (r'"Wersja serwera: " \+ (ViaBridge\.\w+\(\w*\))', r'T.t("apzzy.version.current", \1)'),
    (r'"Konta: " \+ ((?:mc|minecraft)\.getUser\(\)\.getName\(\)|mc\.getSession\(\)\.getUsername\(\)|nick)', r'T.t("apzzy.button.accounts", \1)'),
    (r'" \(natywna, bez Via\)"', '" " + T.t("apzzy.version.native")'),
    (r'"Wersja: " \+ (ViaBridge\.targetName\(\)|v)\b', r'T.t("apzzy.button.version", \1)'),
    (r'line2 = (e\.getMessage\(\) == null \? e\.toString\(\) : e\.getMessage\(\));', r'line2 = T.err(\1);'),
    # zwykle napisy
    (r'"Brak kont - dodaj konto Microsoft albo offline\."', 'T.t("apzzy.accounts.empty")'),
    (r'"\+ Microsoft \(premium\)"', 'T.t("apzzy.accounts.add_microsoft")'),
    (r'"\+ Offline"', 'T.t("apzzy.accounts.add_offline")'),
    (r'"Gotowe"', 'T.t("apzzy.done")'),
    (r'"Anuluj"', 'T.t("apzzy.cancel")'),
    (r'"Pobieranie kodu z Microsoft\.\.\."', 'T.t("apzzy.microsoft.fetching")'),
    (r'"Logowanie Microsoft"', 'T.t("apzzy.microsoft.title")'),
    (r'"Otworz strone logowania"', 'T.t("apzzy.microsoft.open")'),
    (r'"Kopiuj kod"', 'T.t("apzzy.microsoft.copy")'),
    (r'"\(kod skopiowany do schowka\)"', 'T.t("apzzy.microsoft.copied")'),
    (r'"Blad logowania:"', 'T.t("apzzy.microsoft.failed")'),
    (r'"Konto offline"', 'T.t("apzzy.offline.title")'),
    (r'"Nick konta offline \(non-premium\):"', 'T.t("apzzy.offline.prompt")'),
    (r'"Nick"', 'T.t("apzzy.offline.nick")'),
    (r'"Dodaj i zaloguj"', 'T.t("apzzy.offline.add")'),
    (r'"Wersja serwera"', 'T.t("apzzy.version.title")'),
    (r'"Ustawienia Via"', 'T.t("apzzy.version.via_settings")'),
    (r'"Brak ViaFabric - wybor wersji niedostepny"', 'T.t("apzzy.version.unavailable")'),
    (r'"Auto \(wykryj serwer\)"', 'T.t("apzzy.version.auto_detect")'),
    (r'return "Auto";', 'return T.t("apzzy.version.auto");'),
    (r'"Konta"', 'T.t("apzzy.accounts")'),
]

POLISH_LEFT = re.compile(r'"[^"]*(?:Konta|Wersja|Zalogowano|Blad|Logowanie|Gotowe|Anuluj|Usunac|Wejdz|Otworz|Kopiuj|Nick|Dodaj|Brak|Pobieranie|wykryj|natywna)[^"]*"')


def port(version: str) -> None:
    base = ROOT / "versions" / version / "src/main/java/pl/apzzy/switcher/mc"
    files = list(base.glob("gui/*.java")) + [base / "SwitcherMod.java", base / "ViaBridge.java"]
    changed = 0
    for f in files:
        if not f.exists():
            continue
        s = f.read_text(encoding="utf-8").replace("\r\n", "\n")
        n = s
        for pat, rep in RULES:
            n = re.sub(pat, rep, n)
        if n != s:
            changed += 1
            # klasa T jest w pakiecie pl.apzzy.switcher.mc - gui/* potrzebuje importu
            if f.parent.name == "gui" and "import pl.apzzy.switcher.mc.T;" not in n:
                n = re.sub(r"(package pl\.apzzy\.switcher\.mc\.gui;\n)", r"\1\nimport pl.apzzy.switcher.mc.T;", n, 1)
            f.write_text(n, encoding="utf-8", newline="\n")
        for m in POLISH_LEFT.finditer(n):
            line = n[:m.start()].count("\n") + 1
            ctx = n.splitlines()[line - 1].strip()
            if "LOGGER" not in ctx and "T.t(" not in m.group(0):
                print(f"  ? {version} {f.name}:{line}: {ctx[:110]}")
    print(f"{version}: zmienione pliki {changed}")


if __name__ == "__main__":
    for v in sys.argv[1:]:
        port(v)
