# Changelog

All notable changes to Apzzy Switcher. File names use `<mod version>+mc<game version>`.

## [Unreleased]

## [1.0.2] - 2026-12-21

Every game version from 1.8.9 to 26.3.

### Added
- The UI is translated: English and Polish, picked from the game's language (English for every other language). Polish texts now have proper diacritics.
- Microsoft login errors are translated too.

### Fixed
- Microsoft login no longer fails because of a short network outage while waiting for the code.
- Closing the login screen at the last moment no longer adds the account anyway.
- Refreshing a token no longer moves the account to the end of the list.
- A Microsoft outage is no longer reported as an expired session.
- The account list can no longer be lost when the game crashes while saving. A damaged list is copied to `accounts.broken.json` instead of being overwritten.
- Tokens from a config copied from another computer are kept instead of being erased.
- A damaged `master.key` no longer stops tokens from being saved.
- 1.8.9 / 1.12.2: startup crash when ViaFabric started ViaRewind before ViaBackwards (NPE in `BackwardsProtocolLogger`).

### Changed
- Legacy Fabric builds (1.8.9, 1.12.2) extract the ViaVersion API from the ViaFabric dependency at build time, so a fresh clone builds without local-only jars.
- Removed dead code left over from the top-bar rework.
- CI tests the shared code and builds every game version on GitHub Actions.
- 1.8.9 and 1.12.2 get their language files from the same JSON files as every other version.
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

[Unreleased]: https://github.com/ApzzyGzzz/apzzy-switcher/compare/v1.0.2...HEAD
[1.0.2]: https://github.com/ApzzyGzzz/apzzy-switcher/compare/v1.0.1...v1.0.2
[1.0.1]: https://github.com/ApzzyGzzz/apzzy-switcher/releases/tag/v1.0.1
[1.0.0]: https://github.com/ApzzyGzzz/apzzy-switcher/commits/v1.0.1
