# Track 00: Foundation

| | |
|---|---|
| Branch | `feat/00-foundation` |
| Folder | `D:\Repo\PaperVault-00-foundation` |
| Builds in | `E:\Repo\PaperVault-build\00-foundation` |
| Emulator port | 5600 |
| Wave | 0 |
| Start after | nothing; everything else waits for it |
| You may change | `settings.gradle`, `app`, `core-model`, `core-design`, `core-data`, `core-ui` |
| Screens | 11 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

A PaperVault that builds, starts and navigates, with the shared look and the contracts every other track codes against.

## Before you start

- Artefact: `ui/glass/`, `ui/theme/`, `DESIGN.md` (keep its licence notices).
- `docs/design/MOTION.md` and `docs/BACKUP-FORMATS.md`.

## Steps

1. First pull request, small: the Gradle project with app ID `com.worloncode.papervault`, Kotlin, Compose, a version catalog, `android.builder.sdkDownload=false`, and **every module in this table of tracks declared empty** so later tracks never edit `settings.gradle`.
2. Design system in `core-design`: colours, type, glass components, springs, haptics, light and dark.
3. Contracts in `core-model`, each with a fake for tests: `PasswordVault` (candidates for a file, save, remember), `FileStore` (list, open, copy, move, delete, recycle), `LibraryStore`, `PdfEngine`, `BackupCodec`, `SaveTarget` (app library or phone).
4. Navigation: one route per screen group, each opening a placeholder, so tracks only replace their own.
5. Room database with the tables in `docs/BACKUP-FORMATS.md`, and the Keystore key that locks passwords.
6. Shared pieces in `core-ui`: messages with Undo, loading, empty and error states, the save sheets, file options menu.
7. Make the Gradle project meet `docs/RELEASE.md`, so that the CI and release workflows pass.

## Done when

- The app opens on the emulator and reaches every placeholder.
- Another track can add a screen without editing a shared file.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| F35 | Save a copy | viewer_file_actions |
| F38 | Saved | viewer_file_actions |
| F56 | Save to app library | viewer_file_actions |
| F57 | Save to phone | viewer_file_actions |
| M01 | Message after an action | Artefact GlassToast |
| M02 | Undo after removing | Artefact GlassToast |
| M03 | Loading a list | new |
| M04 | Refreshing folders | document_dashboard_screen |
| M05 | Nothing matches | dashboard_list |
| M06 | Password copied | PasswordManagerScreen |
| M07 | Could not save | new |
