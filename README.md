# Apzzy Switcher

In-game account switcher for Minecraft (Fabric) with built-in version switching.

- **Accounts:** Microsoft (premium) via the official device-code login, plus offline (non-premium) nicknames. Switch between them without restarting the game.
- **Versions:** join Java 1.8 → latest and Bedrock servers through the bundled ViaFabricPlus (ViaFabric on older clients).
- **Security:** tokens are stored only encrypted (AES-256-GCM). The key lives outside the game folder, and tokens are never logged.

Download: [Modrinth](https://modrinth.com/mod/apzzy-switcher)

## Building

```
./gradlew -p versions/<minecraft-version> build
```

The jar ends up in `versions/<minecraft-version>/build/libs/`.

## Layout

- `core/`: version-independent logic in plain Java 8 (Microsoft auth, encrypted account store). Shared by every build.
- `versions/<mc>/`: a thin per-version layer (screens, session swap, ViaFabricPlus/ViaFabric bridge).
- `common/resources/`: shared assets (icon).
- `modrinth/`: Modrinth page text and icon.

## License

GPL-3.0-or-later. Bundles ViaFabricPlus / ViaFabric and the ViaVersion projects (GPL-3.0) by the ViaVersion team.
