# Design: track 00, foundation

Goal: an app that builds, starts, opens every route, and gives the other tracks the look and
the contracts, so that no later track needs to edit a shared file. See `../00-foundation.md`.

## Build

- Gradle 9.8.2, AGP 9.2.1, Kotlin 2.3.21 (Artefact's versions), JDK 17, `compileSdk` 36 (the
  shared SDK), `minSdk` 29, `targetSdk` 36. `android.builder.sdkDownload=false`.
- Versions in `gradle/libs.versions.toml`. A Compose BOM that compiles against SDK 36.
- Signing, version and APK path as `docs/RELEASE.md` says. Release: arm64-v8a only.

## Modules

| Module | Kind | Holds | Depends on |
|---|---|---|---|
| `core-model` | Kotlin JVM | data classes, contracts, in-memory fakes | coroutines |
| `core-backup` | Kotlin JVM | empty; track 01 | core-model |
| `backdrop` | Android library | Artefact's liquid glass (Apache-2.0, licence kept) | Compose |
| `core-design` | Android library | colours, type, motion, haptics, glass components | backdrop |
| `core-ui` | Android library | routes, navigator, page shell, states, Undo message, save sheet, file options | core-design, core-model |
| `core-data` | Android library | Room database, Keystore cipher | core-model |
| `engine` | Android library | empty; track 02 | core-model |
| `feature-*` (11) | Android library | one per track 01, 03 to 11; a placeholder screen now | core-ui, core-model |
| `app` | Application | activity, dependency container, navigation graph | all |

Features never depend on each other or on `core-data` or `engine`: they get contracts from
`core-model`, and `app` supplies the implementations. That is what keeps tracks independent.

## Contracts (`core-model`)

- `PasswordVault`: entries; save (only after it opened the file); `candidatesFor(file)` in the
  order file, given, every saved one; remember the one that worked; reveal.
- `FileStore`: list a folder, copy, move, rename, new folder, delete to recycle bin, restore,
  open streams. Each long operation takes a conflict choice and reports progress.
- `LibraryStore`: folders, documents, recents, favourites; observe as `Flow`.
- `PdfEngine`: open (with password), page size, render, save. Track 02 widens it.
- `BackupCodec`: read and write the three formats of `docs/BACKUP-FORMATS.md`.
- `SaveTarget`: app library folder or phone folder.

Each has a fake, so a feature can be built and tested before the real one exists.

## Navigation

Jetpack Navigation Compose. `core-ui` declares every top-level route in one place (`Route`),
and each feature exposes `NavGraphBuilder.<name>Graph(navigator)`. `app` calls them all, once.
A track adds its own sub-routes inside its graph. Features move with `Navigator.go(route)`.

## Data

Room tables for passwords (value locked by an Android Keystore AES-GCM key), password history,
library items, recents, signatures, remembered file passwords. Schema exported to
`core-data/schemas` so later changes can be migrated and tested.

## Look

Values from Artefact's `ClearTheme.kt` and `Motion.kt`, named as in `docs/design/MOTION.md`.
Glass needs Android 12 or 13; on older phones the surface is a translucent fill with a rim.
Font: Plus Jakarta Sans (OFL). Light, dark, system.

## Changes after the EGM design review (2027-01-02)

- **Who implements what.** `app` already builds every contract through a factory in the owning
  module (`PasswordsModule`, `FilesModule`, `LibraryModule`, `LockModule`), which returns a fake
  today. A track replaces the factory's body and never edits `app`. Those four modules and
  `feature-settings` may use `core-data`.
- **Dependencies** reach every graph and every service, widget or extra activity through
  `AppServices` (`context.services`).
- **Calls between features** are routes in `core-ui`, and `Navigator.request()` returns a result
  (pick files, folder or destination; unlock a file).
- **Added contracts:** `SettingsStore` (with the backup keys), `AppLock`, `IdentityGate`,
  `SignatureStore`, `JobRunner`, `SaveService`, `AppLog`, `DatabaseInspector`; `PasswordVault`
  and `LibraryStore` widened (add or import, tags, history, favourites, recents, snapshot and
  replace). Password order: this file's, the one given, favourites, the rest.
- **Engine interfaces** live in `core-model/.../engine/`, which track 02 may change.
- **Room** holds passwords, history, library, recents, signatures, remembered passwords and
  reading places. Track 11 keeps its own database in `feature-extras`.
- **Catalog** already lists biometric, CameraX, WorkManager, Bouncy Castle and Google
  authorisation, for the tracks to use without editing it. Each feature declares its own
  permissions and components in its manifest, and its words in `res/values/strings.xml`.

## Public contact

`papervault@googlegroups.com` in `README.md`, `SUPPORT.md`, `PRIVACY.md` and the About text.

## Tests

- `core-model`: the order of password candidates; fakes obey their contracts.
- `core-data`: database round trip and the Keystore cipher, on the emulator.
- `app`: every route opens (emulator).
- CI runs `test lintDebug assembleDebug`.

## Order

1. Skeleton with every module empty; build; push (other wave-1 tracks can start).
2. Design system. 3. Contracts, fakes, data. 4. Shared UI and navigation. 5. Emulator check.
