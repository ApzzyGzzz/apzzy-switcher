# Security policy

Apzzy Switcher handles Microsoft account tokens, so security reports are taken seriously.

## Reporting a vulnerability

Please **do not open a public issue** for security problems. Report them privately via
[GitHub private vulnerability reporting](https://github.com/ApzzyGzzz/apzzy-switcher/security/advisories/new).

Include the affected mod version, the game version, and steps to reproduce.

## What the mod stores

- `config/apzzy-switcher/accounts.json`: account names, UUIDs and, for Microsoft accounts, an AES-256-GCM encrypted blob with the access and refresh tokens.
- `~/.apzzy-switcher/master.key`: the random encryption key, kept outside the game folder.

If you think your tokens leaked, sign out of all sessions at https://account.live.com/proofs/manage and delete both files.
