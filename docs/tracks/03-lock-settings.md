# Track 03: Opening, lock, settings, updates, developer

| | |
|---|---|
| Branch | `feat/03-lock-settings` |
| Folder | `D:\Repo\PaperVault-03-lock-settings` |
| Builds in | `E:\Repo\PaperVault-build\03-lock-settings` |
| Emulator port | 5606 |
| Wave | 1 |
| Start after | 00 |
| You may change | `feature-lock`, `feature-settings` |
| Screens | 45 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

The app opens, locks and is set up as the old one, in the new look.

**Specification:** `docs/plans/behaviour-rules.md (Lock and privacy, Updates, Security question)`

## Before you start

- **Ask the user** how the developer password check is provided (a build secret; the repo is public, so never commit it or its hash).
- Releases are GitHub Releases on this repo (`docs/RELEASE.md`): the update check reads them.

## Done when

- PIN, fingerprint, auto-lock and the security question behave as the rules say, with tests.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| A01 | Opening | animated_splash_logo |
| A02 | Welcome | Artefact onboarding |
| A04 | Allow file access | permission_service |
| A05 | What's new | WhatsNewDialog |
| A06 | Fingerprint lock | BiometricLockScreen |
| A07 | Enter PIN | PinEntryScreen, approved home-and-lock |
| A08 | Set a PIN | PinPage |
| A12 | Wrong PIN | approved home-and-lock |
| A13 | Confirm PIN | approved home-and-lock |
| A09 | Security question | security_question_service |
| A10 | Leave the app | main |
| A14 | Choose a question | security_question_service |
| A15 | Too many wrong PINs | proposed, pin_entry_screen |
| A16 | Allow notifications | permission_service |
| J01 | Settings | approved settings |
| J02 | Settings search | settings_pages |
| J03 | Appearance | settings_pages |
| J04 | Pick a colour | ColorPickerDialog |
| J05 | Glass and motion | Artefact GlassMotionSettings |
| J06 | Start screen | settings_pages |
| J07 | Lock and privacy | approved settings |
| J25 | Save files to | approved settings |
| J27 | Developer mode, taps left | approved developer-unlock |
| J08 | Auto-lock time | settings_pages |
| J09 | Confirm to remove PIN | settings_screen |
| J10 | About | approved settings |
| J11 | Licences | new (required by reused code) |
| J12 | Update available | UpdateAvailableDialog |
| J13 | Downloading update | UpdateProgressDialog |
| J14 | Update failed | update_dialogs |
| J15 | Enable developer mode | approved developer-unlock |
| J16 | Developer tools | approved settings |
| J17 | Encryption key | developer_screen |
| J18 | Logs | DebugLogsScreen |
| J19 | Database tables | developer_screen |
| J20 | Edit or delete a record | developer_screen |
| J21 | Export database | developer_export |
| J22 | Installing update | InvocationDialog |
| J23 | Already up to date | settings_screen |
| J28 | Settings, no lock set | settings_pages |
| J29 | Update you must install | update_dialogs |
| J30 | Wrong developer password | approved developer-unlock |
| J31 | Log settings | developer_screen |
| J32 | Reading and opening files | Artefact SettingsScreen |
| J33 | Confirm before changing the question | passwordpdf issue 7 |
