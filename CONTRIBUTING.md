# Contributing to Apzzy Switcher

Thanks for helping! Bug reports, feature ideas and pull requests are all welcome.

## Reporting a bug

Open an [issue](https://github.com/ApzzyGzzz/apzzy-switcher/issues/new/choose) and include:

- the Minecraft version, launcher (vanilla, Lunar, Prism, …) and mod version (`1.0.1+mc1.21.8`, …),
- what you did, what you expected and what happened,
- your `latest.log` or crash report.

**Never paste tokens, `accounts.json` or `master.key`.** The mod never writes tokens to logs, so logs are safe to share.

## Pull requests

1. Fork the repo and create a branch.
2. Keep `core/` Java 8 compatible, because it is shared by every game version, including 1.8.9.
3. If you change a per-version screen or mixin, apply the same change to the other versions where it makes sense. `tools/port_topbar.py` shows how a change can be scripted across versions.
4. If you changed `core/` or a translation, run `./gradlew -p core test`. Add a test when you fix a bug there.
5. Build the versions you touched (`./gradlew -p versions/<mc> build`) and run the in-game self-test (`bash tools/selftest.sh <mc>`).
6. Describe what you changed and how you tested it.

By contributing you agree that your contribution is licensed under GPL-3.0-or-later.

## Code style

- Tabs for indentation, as in the existing code.
- Comments may be Polish or English.
- Don't log or print tokens, and don't store them unencrypted.
