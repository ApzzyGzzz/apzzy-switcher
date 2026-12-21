# Apzzy Switcher

**Switch Minecraft accounts in-game without restarting, and join servers of (almost) any version, including Bedrock, from one mod.**

## Features

### Account switcher
- **Microsoft (premium) accounts.** Sign in with Microsoft's official device-code login: the game shows a short code, you enter it at `microsoft.com/link` in your browser, and you're in. Your password is **never** typed into the game or seen by the mod.
- **Offline (non-premium) accounts.** Pick a nickname to play on offline-mode servers and LAN.
- **Instant switching.** Click an account and you're logged in, no restart needed. Chat signing keys and skins are refreshed for Microsoft accounts.
- Tokens refresh automatically, so you stay logged in across sessions.
- Reorder or remove accounts. Every game version started from the same game folder shares one account list.

### Version switcher
- Our own **"Version:"** button in the multiplayer menu lets you pick the server version before you connect.
- **Java Edition 1.8 → latest** and **Bedrock Edition**, where supported. See the table below.
- Powered by the bundled [ViaFabricPlus](https://modrinth.com/mod/viafabricplus) (or [ViaFabric](https://modrinth.com/mod/viafabric) on old clients), so there's nothing extra to install.

## Supported Minecraft versions

| Your game version | Server versions you can join | Bedrock |
|---|---|---|
| 26.3 | 1.8 – 26.3 | ✅ |
| 1.19.4 – 26.2 | 1.8 – newest supported by that build | ✅ where the bundled ViaFabricPlus supports it |
| 1.16.5 – 1.19.3 | via ViaFabric (ViaVersion) | ❌ |
| 1.8.9, 1.12.2 (Legacy Fabric) | via ViaFabric legacy | ❌ |

Download the file that matches your game version. File names end in `+mc<version>`.

**Requires** [Fabric API](https://modrinth.com/mod/fabric-api) (or Legacy Fabric API on 1.8.9/1.12.2). Client-side only.

## Privacy & security
- Your password never passes through the mod. Login happens on Microsoft's website.
- Access and refresh tokens are stored **encrypted (AES-256-GCM)** in `config/apzzy-switcher/accounts.json`. The encryption key lives outside the game folder (`~/.apzzy-switcher/master.key`), so sharing your `.minecraft` folder, configs, logs or crash reports does **not** expose your session.
- Tokens are never written to logs.
- The mod talks only to official Microsoft, Xbox Live and Minecraft services.

## How to use
1. Open the main menu or the multiplayer screen and click **Accounts** in the top-left corner.
2. Click **+ Microsoft (premium)** or **+ Offline** to add an account.
3. Click an account to switch to it.
4. In the multiplayer screen, click **Version** in the top-right corner to choose the server version.

## Notes
- Some servers' anti-cheats may flag version-translation mods. Use at your own risk.
- Offline accounts only work on servers running in offline mode.

## Credits & license
Licensed under **GPL-3.0-or-later**. Bundles **ViaFabricPlus** / **ViaFabric** and the ViaVersion family of projects (GPL-3.0) by the ViaVersion team. All credit for protocol translation goes to them.
