<div align="center">

<img src="modrinth/icon.png" width="128" alt="Apzzy Switcher icon">

# Apzzy Switcher

**Switch Minecraft accounts in-game without restarting, and join servers of (almost) any version, including Bedrock, from one Fabric mod.**

[![Build](https://github.com/ApzzyGzzz/apzzy-switcher/actions/workflows/build.yml/badge.svg)](https://github.com/ApzzyGzzz/apzzy-switcher/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Modrinth](https://img.shields.io/badge/Modrinth-apzzy--switcher-1bd96a?logo=modrinth)](https://modrinth.com/mod/apzzy-switcher)
[![Release](https://img.shields.io/github/v/release/ApzzyGzzz/apzzy-switcher)](https://github.com/ApzzyGzzz/apzzy-switcher/releases/latest)
![Minecraft](https://img.shields.io/badge/Minecraft-1.8.9%20→%2026.3-62b47a)
![Loader](https://img.shields.io/badge/loader-Fabric%20%7C%20Legacy%20Fabric-dbd0b4)

<img src="modrinth/banner.png" width="720" alt="Apzzy Switcher screenshots">

</div>

## Features

### Account switcher
- **Microsoft (premium) accounts.** Uses Microsoft's official device-code login: the game shows a short code, you enter it at `microsoft.com/link`, and you're in. Your password is never typed into the game.
- **Offline (non-premium) accounts.** Pick a nickname for offline-mode servers and LAN.
- **Instant switching.** Click an account and you're logged in, no restart. Chat signing keys, skins and account services are swapped too.
- Tokens refresh automatically. The account list belongs to the game folder, so every version started from the same folder shares it. Launchers and profiles with their own folder have their own list.

### Version switcher
- Our own **Version** button in the multiplayer menu: pick the server version before connecting.
- **Java 1.8 → latest** and **Bedrock** (where supported), powered by the bundled [ViaFabricPlus](https://github.com/ViaVersion/ViaFabricPlus), or [ViaFabric](https://github.com/ViaVersion/ViaFabric) on older clients. Nothing extra to install.

### Your language
The interface is in **English** and **Polish**, following the game's language setting. More translations are welcome: copy `en_us.json` in `common/resources/assets/apzzy-switcher/lang/` to your language code and translate it. That one file covers every game version.

### Plays nicely with other mods
The Accounts and Version buttons are added after every other mod and placed in free space on the top bar. They never cover buttons from other mods, such as proxy mods.

## Supported versions

| Game version | Version engine (bundled) | Servers you can join | Bedrock |
|---|---|---|---|
| 26.3 | ViaFabricPlus 5.1.4 + Bedrock addon | 1.8 – 26.3 | ✅ |
| 26.2 | ViaFabricPlus 5.0.3 + Bedrock addon | 1.8 – 26.3 | ✅ |
| 26.1 – 26.1.2 | ViaFabricPlus 4.5.6 | 1.8 – 26.2 | ✅ |
| 1.21.11 | ViaFabricPlus 4.4.15 | 1.8 – 26.2 | ✅ |
| 1.21.10 | ViaFabricPlus 4.3.6 | 1.8 – 1.21.11 | ✅ |
| 1.21.7 – 1.21.8 | ViaFabricPlus 4.2.5 | 1.8 – 1.21.9 | ✅ |
| 1.21.6 / 1.21.5 / 1.21.4 | ViaFabricPlus 4.2.1 / 4.1.5 / 4.0.5 | 1.8 – newest of that time | ✅ |
| 1.21 – 1.21.3 | ViaFabricPlus 3.4.9 / 3.5.3 | 1.8 – newest of that time | ✅ |
| 1.19.4 – 1.20.6 | ViaFabricPlus 2.7.5 – 3.3.2 | 1.8 – newest of that time | ✅ |
| 1.16.5, 1.17.1, 1.18.2 | ViaFabric + ViaBackwards | 1.8 – 26.3 | ❌ |
| 1.19.2, 1.19.3 | ViaFabric 0.4.9 | 1.8 – own version | ❌ |
| 1.8.9, 1.12.2 (Legacy Fabric) | ViaFabric legacy | 1.8 – 1.21.11 | ❌ |

## Installation

1. Install [Fabric Loader](https://fabricmc.net/) ([Legacy Fabric](https://legacyfabric.net/) on 1.8.9/1.12.2) and [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the jar for **your** game version from [Modrinth](https://modrinth.com/mod/apzzy-switcher) or [Releases](https://github.com/ApzzyGzzz/apzzy-switcher/releases). File names end in `+mc<version>`.
3. Put it in your `mods` folder. The mod is client-side only.

## Usage

1. Main menu or multiplayer screen → **Accounts** (top bar).
2. **+ Microsoft (premium)** or **+ Offline** to add an account; click an account to switch.
3. Multiplayer screen → **Version** to pick the server version.

## Privacy & security

- Your password never passes through the mod. Login happens on Microsoft's website.
- Access and refresh tokens are stored **only encrypted** (AES-256-GCM) in `config/apzzy-switcher/accounts.json`. The key lives outside the game folder (`~/.apzzy-switcher/master.key`), so sharing `.minecraft`, configs, logs or crash reports does not expose a session.
- Tokens are never logged. The mod talks only to official Microsoft, Xbox Live and Minecraft services.

Found a security problem? See [SECURITY.md](SECURITY.md).

## Building from source

Requirements: JDK 21 or newer (JDK 25 for 26.x). The Gradle wrapper is included.

```bash
# one version
./gradlew -p versions/1.21.8 build          # -> versions/1.21.8/build/libs/

# every version, jars copied to dist/
bash tools/build-all.sh

# unit tests of the shared code and the translations
./gradlew -p core test

# in-game self-test (opens a dev client, logs in offline, saves screenshots)
bash tools/selftest.sh 1.21.8
```

### Project layout

| Path | What it is |
|---|---|
| `core/` | Version-independent Java 8 code: Microsoft login, encrypted account store, switching logic. Shared by every build. |
| `versions/<mc>/` | Thin per-version layer: screens, session swap mixin, ViaFabricPlus/ViaFabric bridge, top-bar layout. |
| `common/resources/` | Shared assets (icon). |
| `tools/` | Build, metadata, self-test and Modrinth upload scripts. |
| `modrinth/` | Modrinth page text, icon and banners. |

## Contributing

Bug reports, ideas and pull requests are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) first.

## License & credits

Apzzy Switcher is free software under the **[GNU GPL v3.0 or later](LICENSE)**.

Server version translation is the work of the **ViaVersion team**. This project bundles unmodified releases of [ViaFabricPlus](https://github.com/ViaVersion/ViaFabricPlus), [ViaFabric](https://github.com/ViaVersion/ViaFabric), [ViaVersion](https://github.com/ViaVersion/ViaVersion), [ViaBackwards](https://github.com/ViaVersion/ViaBackwards), [ViaRewind](https://github.com/ViaVersion/ViaRewind) and [ViaBedrock](https://github.com/RaphiMC/ViaBedrock), all under GPL-3.0.

Parts of this project (code, assets and docs) were written with the help of an AI coding assistant, under the author's direction and review.

*Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.*
