# Plan: Plain Settings Screens (J01, J03–J06, J10–J11)

## Scope

Implement the plain settings screens in `feature-settings` matching `docs/design/approved/j-settings.png` and `docs/design/screens.js`:
- **J01** Settings
- **J03** Appearance
- **J04** Pick a colour
- **J05** Glass and motion
- **J06** Start screen
- **J10** About
- **J11** Licences

Out of scope (no-op rows on J01/J03/J10, listed in the PR): Search settings (J02), Save files to (J25), Reading and opening files (J32), Lock and privacy (J07), Saved passwords, Signatures, Developer tools / developer mode (J15–J21, J27, J30), Language, Check for updates / update dialogs (J12–J14, J22–J23, J29). Backup and restore navigates to `Route.Backup`.

## Files

- `feature-settings/src/main/kotlin/com/worloncode/papervault/feature/settings/SettingsGraph.kt` — Navigation routes under `Route.Settings` (`settings`, `settings/appearance`, `settings/appearance/color`, `settings/appearance/glass`, `settings/start`, `settings/about`, `settings/licences`).
- `feature-settings/src/main/kotlin/com/worloncode/papervault/feature/settings/SettingsScreens.kt` — Composables for J01, J03, J04, J05, J06, J10, J11 and shared row/header/dock components.
- `feature-settings/src/main/kotlin/com/worloncode/papervault/feature/settings/SettingsState.kt` — State holder and pure helpers for updating `SettingsStore` and parsing/formatting hex colours.
- `feature-settings/src/main/res/drawable/` — Vector icons for settings rows, dock items, and headers.
- `feature-settings/src/main/res/values/strings.xml` — Screen strings.
- `feature-settings/src/debug/` — Debug-only preview activity (`SettingsPreviewActivity`) if needed to inspect any screen/state directly in light and dark mode.
- `feature-settings/src/test/kotlin/com/worloncode/papervault/feature/settings/SettingsStateTest.kt` — Unit tests for `SettingsStore` updates and hex colour parsing.

## Data (`SettingsStore` only)

All persisted choices go through `services.settings` (`SettingsStore`):
- **J03 Appearance**: `AppSettings.themeMode` (`System`, `Light`, `Dark`), `AppSettings.accentColor` (`Long` ARGB), `AppSettings.fontSizeAdjustment` (`Int`).
- **J04 Pick a colour**: `AppSettings.accentColor` via preset swatches and `#RRGGBB` hex input.
- **J06 Start screen**: `AppSettings.startScreen` (`Home`, `Library`, `OnPhone`), also reflected in J01's "Start screen" row subtitle.
- **J05 Glass and motion**: `AppSettings` has no fields for glass style, frost %, motion, or haptics. To avoid inventing new setting names, J05 will keep local UI state (or use `SettingsStore.getString`/`putString` only if approved; default: in-memory UI state matching the approved defaults `Default`, `50%`, `Calm`, `Haptics = true` without inventing new `SettingsStore` keys).
- **J10 About**: "Check on startup" switch is display-only (or bound to `AppSettings.autoCheckUpdates`? Leaving updates out of scope per instructions, or binding to `autoCheckUpdates` since it already exists in `AppSettings`—will keep it bound to `autoCheckUpdates` unless you prefer it static).

## Tests

Unit tests in `SettingsStateTest.kt` with a fake `SettingsStore`:
- Updating `themeMode` (`System`, `Light`, `Dark`).
- Updating `accentColor` via preset and hex string parsing (accepting `#RRGGBB` / `#AARRGGBB`, rejecting invalid hex).
- Updating `fontSizeAdjustment` within bounds.
- Updating `startScreen` (`Home`, `Library`, `OnPhone`).

## Order

Build, capture light & dark screenshots on `emulator-5606`, compare against `j-settings.png`, tap every control, and commit/push one screen at a time:
1. **J01** Settings
2. **J03** Appearance
3. **J04** Pick a colour
4. **J05** Glass and motion
5. **J06** Start screen
6. **J10** About
7. **J11** Licences

