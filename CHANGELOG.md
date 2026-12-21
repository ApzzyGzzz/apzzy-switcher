# Changelog

All notable changes to Apzzy Switcher. File names use `<mod version>+mc<game version>`.

## [Unreleased]

### Added
- The UI is translated: English and Polish, picked from the game's language (English for every other language). Polish texts now have proper diacritics.
- Microsoft login errors are translated too.

### Fixed
- 1.8.9 / 1.12.2: startup crash when ViaFabric started ViaRewind before ViaBackwards (NPE in `BackwardsProtocolLogger`).

### Changed
- Legacy Fabric builds (1.8.9, 1.12.2) extract the ViaVersion API from the ViaFabric dependency at build time, so a fresh clone builds without local-only jars.
- Removed dead code left over from the top-bar rework.
- CI builds every game version on GitHub Actions.
- Added `.editorconfig`, `CONTRIBUTING.md`, `SECURITY.md` and issue templates.

## [1.0.1] - 2026-12-19

Game versions 1.16.5 – 26.3. 1.8.9 and 1.12.2 stay on 1.0.0.

### Fixed
- The Accounts and Version buttons no longer overlap buttons added by other mods (e.g. proxy mods) or the screen title. They are added after every other mod, placed in free space on the top bar, and shrink with shorter labels when space is tight.

### Added
- Tooltips on the Accounts and Version buttons.

## [1.0.0] - 2026-11-29

First release, for every game version from 1.8.9 to 26.3.

### Added
- In-game account switcher: Microsoft (premium) accounts via the official device-code login, and offline (non-premium) accounts. Switching needs no restart.
- Account tokens stored only encrypted (AES-256-GCM), with the key kept outside the game folder.
- Server version picker built on bundled ViaFabricPlus (1.19.4+, with Bedrock where supported) or ViaFabric (older clients).

[Unreleased]: https://github.com/ApzzyGzzz/apzzy-switcher/compare/v1.0.1...HEAD
[1.0.1]: https://github.com/ApzzyGzzz/apzzy-switcher/releases/tag/v1.0.1
[1.0.0]: https://github.com/ApzzyGzzz/apzzy-switcher/commits/v1.0.1
