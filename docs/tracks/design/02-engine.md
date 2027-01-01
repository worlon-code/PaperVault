# Design: track 02, PDF and document engine

Goal: Artefact's Rust engine runs on the phone and answers typed Kotlin contracts that tracks 07,
08, 09 and 10 can code against without seeing Rust. See `../02-engine.md`. No screens.

## Source and build

- `engine/` is both the Android library and a Cargo workspace (`Cargo.toml`, `mobile/`,
  `crates/`, `vendor/`, `assets/`), copied from Artefact commit `811c5516`. Copied rather than a
  submodule, so a clone builds and fixes can be made here. Not copied: OCR models (scan uses
  Tesseract). Changes to the copy are listed in `engine/README.md`.
- Gradle runs `cargo ndk` (arm64-v8a; x86_64 in debug) and then `uniffi-bindgen`. Rust 1.99.0.
  A missing tool fails the build with what to install.
- **Prebuilt cache.** Compiling the engine takes much memory and every track has its own cargo
  folder. The build hashes the engine sources (all of `engine/` but `src/`), the ABI and the NDK
  version. `<cache>/<hash>/` holds the `.so` files and bindings; on a hit cargo does not run, on a
  miss the result is stored. The cache is `PAPERVAULT_ENGINE_CACHE`, else `engine` beside
  `RUSTUP_HOME` (on the user's PC: `common\engine`). With neither set there is no cache. A hit
  needs no Rust at all.
- On exFAT (the user's E:) `tool/unpack-crates.ps1` unpacks the crates, and the build calls the
  toolchain without rustup's proxy.

## Contracts (`core-model`, package `engine`)

Typed, split by who uses them. No tool names, JSON or engine types cross this line.

| Interface | Used by | Holds |
|---|---|---|
| `PdfEngine` | all | `open`, `combine`, `fromImages`, `fromText`, `createId` |
| `PdfDocument` | 07 | information (title, signed, locked, permissions, fields, attachments), page sizes, `render` (whole page or a tile), outline, links, attachments, comments, `close` |
| `PdfText` | 07, 09 | page text, search hits with rectangles, glyph ranges for selection, paragraphs for read aloud, add a hidden OCR text layer |
| `PdfEditor` | 08, 07 | marks (highlight, underline, strike, ink, note, text, picture), watermark, page numbers, page order, turn, delete, insert, extract, split, crop, text and picture edits, links, undo and redo |
| `PdfForms` | 08 | list fields, fill, flatten |
| `PdfRedactor` | 08 | mark by rectangle or words, apply |
| `PdfSecurity` | 08 | set and remove passwords |
| `PdfSigning` | 08 | sign with a `.p12`, visible or hidden; list and check signatures |
| `PdfExport` | 08, 10 | Word, Excel, PowerPoint, text, page pictures, smaller copy |
| `OfficeEngine` | 10 | open Word, workbook or slides; each has its own document interface; export to PDF; save |

`PdfDocument` exposes the others as properties (`text`, `editor`, `forms`, ...), so a caller holds
one object per file. `render` changes from `IntArray` to a `PageImage(width, height, pixels)`,
because a caller cannot know the height the engine chose.

These files are in `core-model`, which track 00's design gives to this track. They go in a separate
`core: engine contracts` pull request first, as `docs/tracks/README.md` asks, so the other tracks
can start. Later additions go the same way. Fakes for them are added with them.

## Behaviour

- **One session** for the app, made on first use. Edits and saves run one at a time; renders run
  on two threads; nothing blocks the main thread. `release_memory` on `onTrimMemory`.
- **Errors** are `NeedsPassword`, `WrongPassword`, `DamagedFile`, `NotAllowed` (permissions or
  read-only) and `EngineFailed(message)`. No engine exception leaves the module.
- **Passwords** are arguments only: never kept, logged or put in an error message.
- **Saving** writes to a temporary file in the cache, copies it to the caller's stream and deletes
  it. A signed document is saved as an incremental update (`full: false`), so its signatures stay
  valid. A protected document stays protected unless the caller removed the password.
- **Signing** needs the `.p12` as a file: the caller passes a path it owns.
- **Redaction** is reported done only after `apply` and a full rewrite, never an incremental one,
  which would keep the removed text in the file.
- The caller opens `content://` files into its own storage first; the engine takes paths only.

## What the engine cannot do

Reported to the user before any library is added (the decision on record is Rust engine only).

| Gap | Seen | Proposed |
|---|---|---|
| XFA forms (E13) | there is a `crates/xfa`; what the phone interface exposes is untested | test it on the Flutter app's XFA test forms, then decide |

Also to be proven by a test before it is claimed: timestamps, trust checking of signatures,
keeping unknown parts of Office files on save, and `.doc`, `.xls`, `.ppt` editing.

## Certificate locking (F20, F21)

The engine has only the password security handler (`crates/crypt`), not `Adobe.PubSec`. The user
decided (2027-01-02): do it in Kotlin with Bouncy Castle (`bcprov`, plus `bcpkix` at the same
version, added to the catalog by a `core:` change); no other PDF library. The Flutter app's
`lib/services/pdf_pubsec.dart` and `pubsec_envelope.dart` are the guide. `PdfSecurity` gets
`lockFor(certificates)` and `PdfEngine.open` accepts a `.p12` for a certificate-locked file;
unlocking yields a plain temporary copy in the cache, which the engine opens and which is deleted
on close. Done only when a locked file also opens in another PDF reader. Test fixtures: the
Flutter app's `pubsec` PDFs (made up), with identities that can be committed (none that are keys),
or made at run time.

## Tests

Instrumented tests in `engine/src/androidTest`, as the engine runs only on Android here. Fixtures
are made up: generated by `make_fixtures.py`, or the Flutter app's `damaged` and `signatures` PDFs.
No key files: signing tests create an identity at run time.

- Open: plain, password (a file written without the engine), wrong and no password, damaged files.
- Render: known pixels.
- Each write: do it, save, open the saved file, check. Redaction: the text is not in the
  extracted text **or** in the decompressed bytes of the saved file. Protect: the saved file needs
  the password. Sign: our check passes, a changed byte fails it, and `openssl cms -verify` on a
  pulled file agrees.
- Office: open, change one thing, save, open again; the untouched parts of the package are equal.

## Order

1. Proof: both ABIs build, APK size, a page rendered, a locked file opened. **Report.**
2. Prebuilt cache. `core:` pull request with the contracts and fakes.
3. PDF: information and text, pages, marks, forms, protect, sign, redact, export.
4. Office: Word, workbook, slides.
5. Licence notices (`NOTICE`, `CREDITS.md`), EGM review, pull request.
