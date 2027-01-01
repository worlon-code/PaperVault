# Artefact

The design we want to follow. `D:\Repo\Artefact`, commit `811c5516`.

## What is in the repo

| Path | What |
|---|---|
| `android/` | The Kotlin and Jetpack Compose app that current releases are built from |
| `android/backdrop/` | The liquid-glass library (Apache-2.0, from Kyant0/AndroidLiquidGlass) |
| `engine/` | Rust document engine: PDF, Word, Excel, PowerPoint, images |
| `rust-app/` | A newer all-Rust app. Not our reference |

## Design (`DESIGN.md` there is the full rule book)

- The document is the hero; controls float over it as glass.
- One obvious action on each screen. Everything reacts to touch (press scale, haptics).
- Accent colours (`Candy`): Sky `#0A84FF` main action, Tomato `#FF5B4F` delete and errors,
  Lemon `#FFC21A` changed value, plus Mint, Lime, Grape, Bubblegum, Tangerine for tools.
- Surfaces use soft pastel card tones and a gradient wallpaper, light and dark.
- Type: Plus Jakarta Sans through named styles (Hero, Headline, Title, Body, Label, Caption).
- Motion: named springs, adjustable in Settings; leaving is faster than arriving.
- Corners: capsules for controls, 20 to 30 dp for panels. Touch targets at least 44 dp.
- A plain "Clean" look is offered as an alternative to glass.

Where to look in `android/app/src/main/java/com/chethan616/clearpdf/ui/`:

| Need | Files |
|---|---|
| Colour, type | `theme/ClearTheme.kt` |
| Glass, motion, haptics | `glass/` |
| Home | `home/HomeScreen.kt`, `home/Cards.kt`, `home/CreateDock.kt` |
| Files, settings, tools | `desk/` |
| Reader and editing | `viewer/` |
| Tool pages | `ToolScreens.kt` |

Screenshots: `docs/media/` there, and its README.

`minSdk` is 29 (Android 10). The glass code checks for Android 12 and 13, so older phones
appear to get less of the effect.

## Features (from its README)

- PDF: read, search, highlight, draw, edit text and pictures, fill forms, sign (also with a
  certificate), organise, crop, combine, split, compress, password-protect, read aloud.
- Word: open and edit `.docx`, `.doc`, `.odt`, `.rtf`, Markdown, text.
- Spreadsheets: edit `.xlsx`, `.xls`, `.ods`, `.csv`.
- Slides: view and present `.pptx`.
- Scanner, on-device OCR, QR read and make.
- Notes, to-do lists, voice memos, mind maps, photo editor, home-screen widgets.
- Quick Preview over other apps, tabs for open documents, app lock, twelve languages.
- No internet permission.

## The engine

`engine/mobile` builds `libartefact.so` with Kotlin bindings (UniFFI). It could replace
Syncfusion in our app, including signing, redaction, forms, XFA, Word and Excel. This is a
candidate, not a decision. To check before choosing it:

- build it for arm64 on this PC (needs Rust, `cargo-ndk` and an NDK, all on E:);
- APK size;
- password encryption and certificate signing against the Flutter app's test files;
- which crates and assets we can leave out.
