# Track 01: Backups and restore

| | |
|---|---|
| Branch | `feat/01-backup` |
| Folder | `D:\Repo\PaperVault-01-backup` |
| Builds in | `E:\Repo\PaperVault-build\01-backup` |
| Emulator port | 5602 |
| Wave | 1 |
| Start after | 00 first pull request (the skeleton); contracts before the screens |
| You may change | `core-backup` (plain Kotlin), `feature-backup` |
| Screens | 24 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

Everything in the old app's local and Google Drive backups comes back.

**Specification:** `docs/plans/stage-1-backups.md`

## Before you start

- `docs/BACKUP-FORMATS.md`.
- **Ask the user** to make an Android OAuth client in the Flutter app's Google Cloud project for `com.worloncode.papervault`: one with the release SHA-1, one with the SHA-1 of your debug key (`keytool -list -v -keystore $env:ANDROID_USER_HOME\debug.keystore -storepass android`).
- Test files made by the Flutter code from made-up data, on a copy of the Flutter repo under `E:\Repo`, never in `D:\Repo\passwordpdf`.

## Done when

- Every format opens; wrong passphrase and changed bytes are refused, in tests.
- A Drive backup made by the old app restores on the emulator.
- A PaperVault backup restores in the old app.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| A03 | Bring your data | new |
| D01 | Backup and restore | approved settings |
| D02 | Set a passphrase | _PassphraseDialog |
| D03 | Backup ready | password_manager_screen, settings_screen |
| D04 | Pick a backup file | password_restore, settings_screen |
| D05 | Enter passphrase | _PassphraseDialog |
| D06 | Wrong passphrase or damaged | password_restore |
| D07 | Review passwords | restore_conflict_table |
| D08 | Rename on import | restore_conflict_table |
| D09 | Review documents | approved settings, LibraryReviewScreen |
| D10 | Replace the library | LibraryReviewScreen |
| D11 | Restore done, undo | LibraryReviewScreen |
| D12 | Drive, not connected | cloud_backup_views |
| D13 | Drive, connected | cloud_backup_views |
| D14 | Signatures to include | CloudBackupScreen |
| D15 | Working | cloud_backup_service |
| D16 | What to restore | CloudBackupScreen |
| D17 | Restore summary | restoreEach |
| D18 | Delete Drive backups | cloud_backup_screen |
| D19 | No connection | drive_client |
| D20 | Choose what to restore | library_review_screen |
| D21 | Confirm before Drive | cloud_backup_screen |
| D22 | Drive passphrase | cloud_backup_screen |
| D23 | Sign out of Google access | cloud_backup_views |
