"""Wrzuca jary z dist/ jako wersje projektu na Modrinth (oficjalne API v2).

Token: utworz Personal Access Token na https://modrinth.com/settings/pats z uprawnieniami
"Read projects", "Read versions", "Create versions", "Write versions" i zapisz go
w pliku ~/.modrinth-token (POZA repo) albo w zmiennej srodowiskowej MODRINTH_TOKEN.
Token nigdy nie jest wypisywany ani zapisywany przez ten skrypt.

Uzycie:
  python tools/modrinth_upload.py --dry-run      # tylko pokaz, co zostanie wrzucone
  python tools/modrinth_upload.py                # wrzuc brakujace wersje
Wersje, ktore juz sa na Modrinth (ten sam version_number), sa pomijane.
"""
import argparse
import json
import os
import pathlib
import sys
import urllib.error
import urllib.request
import uuid

ROOT = pathlib.Path(__file__).resolve().parent.parent
PROJECT = "apzzy-switcher"
API = "https://api.modrinth.com/v2"
UA = "apzzy-switcher-uploader/1.0 (github.com/ApzzyGzzz/apzzy-switcher)"
FABRIC_API = "P7dR8mSH"
MOD_VERSION = "1.0.2"

# co nowego w tej wersji (pokazywane na gorze changelogu kazdego pliku)
CHANGES = [
    "The mod is now translated: English and Polish, following the game's language setting.",
    "Fixed: Microsoft login failed after a short network outage while waiting for the code.",
    "Fixed: the account list could be lost if the game crashed while saving, and a damaged list was silently overwritten.",
    "Fixed: refreshing a login moved the account to the end of the list.",
    "Fixed: tokens from a config copied from another computer were erased.",
]
# dodatkowo tylko dla wybranych wersji gry
CHANGES_FOR = {
    v: ["Fixed: the game could crash at startup when ViaRewind loaded before ViaBackwards."] for v in ("1.8.9", "1.12.2")
}

# folder w versions/ -> (wersje gry na Modrinth, loader, silnik wersji, Bedrock)
BUILDS = {
    "26.3":   (["26.3"], "fabric", "ViaFabricPlus 5.1.4 + Bedrock addon 1.2.0", True),
    "26.2":   (["26.2"], "fabric", "ViaFabricPlus 5.0.3 + Bedrock addon 1.0.2", True),
    "26.1.2": (["26.1", "26.1.1", "26.1.2"], "fabric", "ViaFabricPlus 4.5.6", True),
    "1.21.11": (["1.21.11"], "fabric", "ViaFabricPlus 4.4.15", True),
    "1.21.10": (["1.21.10"], "fabric", "ViaFabricPlus 4.3.6", True),
    "1.21.8": (["1.21.7", "1.21.8"], "fabric", "ViaFabricPlus 4.2.5", True),
    "1.21.6": (["1.21.6"], "fabric", "ViaFabricPlus 4.2.1", True),
    "1.21.5": (["1.21.5"], "fabric", "ViaFabricPlus 4.1.5", True),
    "1.21.4": (["1.21.4"], "fabric", "ViaFabricPlus 4.0.5", True),
    "1.21.3": (["1.21.2", "1.21.3"], "fabric", "ViaFabricPlus 3.5.3", True),
    "1.21.1": (["1.21", "1.21.1"], "fabric", "ViaFabricPlus 3.4.9", True),
    "1.20.6": (["1.20.5", "1.20.6"], "fabric", "ViaFabricPlus 3.3.2", True),
    "1.20.4": (["1.20.3", "1.20.4"], "fabric", "ViaFabricPlus 3.1.2", True),
    "1.20.2": (["1.20.2"], "fabric", "ViaFabricPlus 2.10.1", True),
    "1.20.1": (["1.20.1"], "fabric", "ViaFabricPlus 2.8.7", True),
    "1.19.4": (["1.19.4"], "fabric", "ViaFabricPlus 2.7.5", True),
    "1.19.3": (["1.19.3"], "fabric", "ViaFabric 0.4.9 (servers 1.8 - 1.19.3)", False),
    "1.19.2": (["1.19.2"], "fabric", "ViaFabric 0.4.9 (servers 1.8 - 1.19.2)", False),
    "1.18.2": (["1.18.2"], "fabric", "ViaFabric 0.4.22 + ViaBackwards 5.12.3 (servers 1.8 - 26.3)", False),
    "1.17.1": (["1.17.1"], "fabric", "ViaFabric 0.4.22 + ViaBackwards 5.12.3 (servers 1.8 - 26.3)", False),
    "1.16.5": (["1.16.5"], "fabric", "ViaFabric 0.4.22 + ViaBackwards 5.12.3 (servers 1.8 - 26.3)", False),
    "1.12.2": (["1.12.2"], "legacy-fabric", "ViaFabric legacy with ViaVersion, ViaBackwards and ViaRewind (servers 1.8 - 1.21.11)", False),
    "1.8.9":  (["1.8.9"], "legacy-fabric", "ViaFabric legacy with ViaVersion, ViaBackwards and ViaRewind (servers 1.8 - 1.21.11)", False),
}


def token() -> str:
    t = os.environ.get("MODRINTH_TOKEN")
    if not t:
        f = pathlib.Path.home() / ".modrinth-token"
        if f.is_file():
            t = f.read_text(encoding="utf-8").strip()
    if not t:
        sys.exit("Brak tokenu: zapisz go w ~/.modrinth-token albo ustaw MODRINTH_TOKEN.")
    return t


def call(method, path, tok, body=None, ctype=None):
    req = urllib.request.Request(API + path, data=body, method=method)
    req.add_header("User-Agent", UA)
    req.add_header("Authorization", tok)
    if ctype:
        req.add_header("Content-Type", ctype)
    try:
        with urllib.request.urlopen(req, timeout=300) as r:
            return r.status, json.loads(r.read() or b"null")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf-8", "replace")[:500]


def multipart(data: dict, file_path: pathlib.Path):
    b = uuid.uuid4().hex
    parts = [
        f"--{b}\r\nContent-Disposition: form-data; name=\"data\"\r\nContent-Type: application/json\r\n\r\n".encode()
        + json.dumps(data).encode() + b"\r\n",
        f"--{b}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{file_path.name}\"\r\n"
        f"Content-Type: application/java-archive\r\n\r\n".encode() + file_path.read_bytes() + b"\r\n",
        f"--{b}--\r\n".encode(),
    ]
    return b"".join(parts), f"multipart/form-data; boundary={b}"


def changelog(folder, engine, bedrock):
    gv = ", ".join(BUILDS[folder][0])
    head = (f"**{MOD_VERSION} for Minecraft {gv}**\n\n" + "".join(f"- {c}\n" for c in CHANGES + CHANGES_FOR.get(folder, [])) + "\n**Features:**\n") if CHANGES else f"**Initial release for Minecraft {gv}.**\n\n"
    return (head
            + f"- In-game account switcher: Microsoft (premium) via device-code login and offline accounts, switched without restarting.\n"
            f"- Tokens are stored encrypted (AES-256-GCM); the key is kept outside the game folder.\n"
            f"- Server version switching powered by bundled {engine}."
            + (" Bedrock servers supported." if bedrock else " No Bedrock support on this game version.")
            + ("\n- Requires Fabric API." if BUILDS[folder][1] == "fabric" else "\n- Legacy Fabric API modules are bundled."))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("only", nargs="*", help="tylko te foldery wersji")
    a = ap.parse_args()
    tok = None if a.dry_run else token()

    existing = set()
    if tok:
        st, proj = call("GET", f"/project/{PROJECT}", tok)
        if st != 200:
            sys.exit(f"Nie widze projektu {PROJECT} (HTTP {st}). Czy token ma uprawnienie 'Read projects'?")
        project_id = proj["id"]
        st, vers = call("GET", f"/project/{PROJECT}/version", tok)
        existing = {v["version_number"] for v in vers} if st == 200 else set()
    else:
        project_id = "<dry-run>"

    ok = fail = 0
    for folder, (gvs, loader, engine, bedrock) in BUILDS.items():
        if a.only and folder not in a.only:
            continue
        number = f"{MOD_VERSION}+mc{folder}"
        jar = ROOT / "dist" / f"apzzy-switcher-{number}.jar"
        if number in existing:
            print(f"= {number}: juz jest na Modrinth, pomijam")
            continue
        if not jar.is_file():
            print(f"! {number}: brak {jar.name} w dist/, pomijam")
            continue
        data = {
            "project_id": project_id,
            "name": f"Apzzy Switcher {MOD_VERSION} for MC {gvs[0]}" + (f"–{gvs[-1]}" if len(gvs) > 1 else ""),
            "version_number": number,
            "changelog": changelog(folder, engine, bedrock),
            "dependencies": [{"project_id": FABRIC_API, "dependency_type": "required"}] if loader == "fabric" else [],
            "game_versions": gvs,
            "version_type": "release",
            "loaders": [loader],
            "featured": folder in ("26.3", "1.21.11", "1.21.8", "1.20.1", "1.8.9"),
            "status": "listed",
            "file_parts": ["file"],
            "primary_file": "file",
        }
        size = jar.stat().st_size / 1e6
        if a.dry_run:
            print(f"+ {number}: {jar.name} ({size:.1f} MB) -> {loader} {gvs}")
            continue
        body, ct = multipart(data, jar)
        st, res = call("POST", "/version", tok, body, ct)
        if st == 200:
            ok += 1
            # srodowisko (tylko klient) ustawia sie przez API v3
            req = urllib.request.Request(f"https://api.modrinth.com/v3/version/{res['id']}", method="PATCH",
                                         data=json.dumps({"environment": "client_only"}).encode())
            req.add_header("User-Agent", UA)
            req.add_header("Authorization", tok)
            req.add_header("Content-Type", "application/json")
            try:
                urllib.request.urlopen(req, timeout=60)
            except urllib.error.HTTPError as e:
                print(f"  (nie ustawiono environment: HTTP {e.code})")
            print(f"+ {number}: wrzucono ({size:.1f} MB)")
        else:
            fail += 1
            print(f"x {number}: HTTP {st} {res}")
    print(f"\nWrzucono: {ok}, bledy: {fail}")


if __name__ == "__main__":
    main()
