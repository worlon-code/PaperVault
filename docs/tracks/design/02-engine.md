# Design: track 02, PDF and document engine

PaperVault is an Android app in Kotlin that replaces the owner's Flutter app (PDF Manager). Its
screens are built by parallel "tracks" (`../README.md`). They need one engine that reads, changes
and converts PDF and Office files. The owner chose the Rust engine of Artefact
(github.com/ArtefactApp/Artefact), which already does most of this, so that we do not write or
license one.

**Goal.** The engine runs on the phone behind typed Kotlin contracts in `core-model`, so that
tracks 07 (reader), 08 (tools), 09 (scan) and 10 (office) never see Rust. See `../02-engine.md`.

**Not in this design:** screens; OCR (track 09, Tesseract); locking a file for a certificate (F20: a
future feature, https://github.com/worlon-code/PaperVault/issues/5); repair, print, compress
to a target size, measuring and certificate import (added to the contracts when track 08 builds
their screens). The editing calls of issue 24 were built after the first pull request; see "Editing" below.

Two kinds of locked PDF are named apart here: **password-locked** (the engine handles it) and
**certificate-locked** (`Adobe.PubSec`, which this track adds for opening only).

## Source and build

- `engine/` is both the Android library and a Cargo workspace (`Cargo.toml`, `mobile/`,
  `crates/`, `vendor/`, `assets/`), copied from Artefact commit `811c5516`. Artefact's OCR models
  are not copied. Changes to the copy are listed in `engine/README.md`. Cargo still fetches some
  libraries from GitHub at pinned commits.
- Gradle runs `cargo ndk` (arm64-v8a, and x86_64 in debug) and then `uniffi-bindgen`, with
  Rust 1.99.0. A missing tool fails the build with what to install.
- **Build cache.** Compiling the engine takes about 30 minutes on CI and several GB of memory. The
  two cargo tasks become cacheable Gradle tasks: inputs are the engine sources without `src/`
  (the Kotlin side), the ABIs, the Rust, NDK and cargo-ndk versions. Tool paths and git-ignored test data
  are not inputs, and the sources are checked out with LF endings, so every checkout gets the
  same key. A `core:` change to
  `settings.gradle.kts` puts the local build cache in one folder for all tracks on the owner's PC
  (`E:\Repo\PaperVault-build\common\build-cache`). A track that hits the cache neither runs cargo
  nor needs Rust. Release builds always compile.
- The owner's E: drive is exFAT: `tool/unpack-crates.ps1` unpacks crates there, and the build
  calls the Rust toolchain without rustup's proxy.

## Contracts (`core-model`, package `engine`)

Split by who uses them. No tool names, JSON or types generated from Rust appear in them.

| Interface | Used by | Holds |
|---|---|---|
| `PdfEngine` | all | `open` (with a password, or a `.p12` and its password), `combine`, `createCertificate` |
| `PdfDocument` | 07, 09 | `addTextLayer`, title, signed, locked, permissions, fields; page sizes; `render` (whole page or part); outline, links, attachments, comments; `save`, `saveUnprotectedCopy`; `close` |
| `PdfText` | 07, 09 | page text, search hits with rectangles, glyph ranges for selection, paragraphs for read aloud |
| `PdfEditor` | 08 | turn, delete, move, insert, crop and extract pages; undo, redo |
| `PdfMarks` | 08, 07 | highlight, underline, strike, draw, note, write text, put a picture, watermark, page numbers, remove a comment |
| `PdfContent` | 08 | rewrite a paragraph; move, replace and remove a picture |
| `PdfLinks` | 08 | add and remove web and page links |
| `PdfForms` | 08 | list, fill, flatten |
| `PdfRedactor` | 08 | mark an area or words, apply |
| `PdfSecurity` | 08 | set and remove passwords |
| `PdfSigning` | 08 | sign with a `.p12` (visible or hidden), list and check signatures |
| `PdfExport` | 08, 10 | Word, Excel, PowerPoint, text, smaller PDF copy |
| `OfficeEngine` | 10 | Word and workbook documents: view, edit, save, export to PDF. Slides: view, present, export |

One **session** is the engine's table of open documents, shared by every contract.

`PdfDocument` exposes the others as properties, so a caller holds one object per file. `render`
returns `PageImage(width, height, pixels)` (ARGB, row by row) instead of today's bare `IntArray`,
because the caller cannot know the height the engine chose.

These files belong to this track (`00-foundation.md`). They land in `core:` pull requests as
`../README.md` asks, by who needs them: first `PdfEngine`, `PdfDocument` and `PdfText` with fakes
(tracks 07 and 09 come first), then each other interface together with its implementation. Office
documents have no fake: track 10 starts after this track and uses the real engine.

## Behaviour

- **One session** for the app, made on first use. The engine holds one lock, so a long save,
  export or redaction delays other calls, including the start of a render. Renders themselves run
  outside the lock, two at a time. Nothing, `close` and `release_memory` included, runs on the
  main thread, and `close` waits for the file's running renders.
- **Errors** are `NeedsPassword`, `WrongPassword`, `NeedsCertificate`,
  `WrongCertificate` (not a recipient), `UnsupportedLock` ("cannot open this kind of lock":
  AES-GCM and unknown handlers),
  `DamagedFile`, `NotAllowed` (permissions, read-only, a full rewrite of a signed file, a
  certificate-locked file) and `EngineFailed(message)`. Elliptic-curve certificates also give
  `UnsupportedLock`.
- **Passwords** are never stored, logged or put in an error. The engine holds a file's password in
  memory while the file is open.
- **Saving** writes a temporary file in the app's cache, copies it to the caller's stream and
  deletes it. The engine counts the document as saved as soon as the temporary file exists, so
  `PdfDocument` keeps its own "unsaved" state, cleared only after the copy succeeded. A failed copy
  can be retried. Temporary files left by a killed process are deleted when the engine is first used. A password-locked file stays locked unless the caller removed the password.
- **Signed files** are saved as an incremental update (`full: false`; saving to a new path is
  otherwise a full rewrite), which keeps the signed bytes. Redaction,
  password changes and other edits that need a full rewrite are refused with `NotAllowed`.
- **Office files** are saved only as their own kind, so that a save never drops formulas, formatting
  or a password. A password-locked spreadsheet and an `.xlsb` cannot be saved yet.
- After signing, the document counts as unsaved until the signed file reaches the caller.
- **Redaction** is done only after `apply` and a full rewrite, which drops the removed text.
- The caller copies `content://` files into its own storage first; the engine takes paths.

## Editing (issue 24)

Each call uses a tool the engine already has. Two things changed in `mobile/`: a link carries its
annotation index, and recognizing text runs outside the engine's lock.

- **Password-locked files** stay locked when saved. `combine` and `extract` write a new file with no
  lock, so they refuse a locked input unless the caller passes `allowUnlocked` after warning; that
  copy has neither the password nor the owner's restrictions. `insertFrom` refuses a locked source.
  A certificate-locked file refuses every change, `extract` included, and `combine` cannot take one.
- **Signed files.** Changes that can be appended (comments, page changes, watermark, text and
  picture edits, links, the text layer) are saved as incremental updates: the signed bytes stay, and
  the signature check may then report changes, so the screen warns. Changes that need a full rewrite
  (redaction, passwords, flatten, the smaller copy) are refused with `NotAllowed`. Files written by
  `extract` and `combine` do not carry valid signatures.
- **Indexes** of comments, pictures and links move with every change: list them again.
- **No partial output** from the engine: `combine` and `extract` write a temporary file first. A
  caller's stream that fails midway keeps what it had taken.
- **Progress and cancel** exist for the text layer only: the recognizer is called once per page it
  reads. Cancelling, even while the last page is read, applies nothing. The other calls have no
  progress; callers run them as jobs with no percentage.
- **Text layer.** `PdfDocument.addTextLayer` takes a recognizer (track 09 supplies Tesseract). The
  engine renders each page that has no text, places the words unseen and returns how many pages
  gained text. Edits wait meanwhile; drawing does not.
- **Split** is `extract` once per part. Editing a link is removing and adding it.

## Opening certificate-locked files (F21)

Done in the Rust engine; a spike on the Flutter app's pyHanko-written files showed it works for
RSA certificates.

- `crates/sign` `pkcs12::open` reads the `.p12`. The recipient envelope (`cms`) is opened with its
  RSA key through `aws-lc-rs`, as signing uses it. The file key follows ISO 32000-2 7.6.5.
  `crates/crypt` gets a constructor from a file key, `crates/cos` an open that asks for one.
  Only crates already in `Cargo.lock`.
- The document is **read-only**. Opening and drawing decrypt in memory only: the page drawer,
  which takes a password and not a key, gets an unencrypted copy that never touches disk.
- The only save is an explicit "save an unprotected copy", after a warning that the certificate
  lock is removed and signatures will no longer verify. It passes through the temporary file of
  "Saving" above. Exports, the smaller copy and saving attachments are refused. The screen, not
  the engine, shows the warning.
- Built and proven on a phone (2027-01-02): reading the `.p12`, drawing the pages, RC4, AES-128 and
  AES-256, OAEP, two recipients. Elliptic-curve certificates are **not supported** and give
  `UnsupportedLock` (issue 5).

## Engine limits

No library is added without the owner's approval. Known: no AES-GCM (refused). The sender's print and copy limits in a
certificate-locked file are not read, and an unknown method in an old-style password lock reads as
unreadable text (issue for both). Unproven until
tested: XFA forms (E13), signature trust and timestamps, keeping unknown parts of Office files on
save, editing `.doc` and `.xls`.

## Alternatives considered

| Choice made | Instead of | Why |
|---|---|---|
| Copy Artefact's source | Git submodule | A clone builds without submodules, and fixes can be made here |
| Gradle build cache | A published AAR; our own hash cache | No release to publish; Gradle already hashes inputs and stores safely |
| Typed Kotlin contracts over the engine's tool calls | Passing tool names and JSON to tracks | Errors show at compile time; the engine can change behind them |
| One session | One per document | Renders already run outside the lock; combining files expects one |
| Certificate opening in the Rust engine | Bouncy Castle in Kotlin | One PDF reader; the engine already decrypts objects |
| Temporary file on save | A new in-memory save call | No change to the engine |

## Risks

| Risk | Handling |
|---|---|
| A hostile or huge file aborts the app (the engine catches panics, not running out of memory) | Accepted for now; a separate process only if it happens |
| Long work blocks other calls | Callers show progress and run it as a job (`JobRunner`) |
| The copied engine falls behind upstream fixes | `engine/README.md` records the commit; compare before each release |
| APK grows by the engine's size (about 88 MB, 41 MB compressed) | Accepted by the owner (2027-01-02) |
| Decrypted certificate content leaves the app | Read-only; the only way out is the warned unprotected copy |
| Passwords stay in memory while a file is open | Never stored or logged; released on close |
| A save or export drops a lock | Own kind only; no save where the lock cannot be kept |
| Instrumented tests do not run in CI | Run on the owner's phone before each pull request; the result goes in the description |

## Tests

Instrumented tests in `engine/src/androidTest`. Fixtures are made up: the two small PDFs of
`make_fixtures.py` (one password-locked by that script, not by the engine), and the Flutter app's
`damaged`, `signatures` and `pubsec` files. Anything with a private key is never committed: such
fixtures are pushed to the device from the read-only Flutter checkout, and the tests that need
them are skipped where they are absent.

- Open: plain; right, wrong and no password; damaged files; certificate-locked with the right
  `.p12` (page text and pixels), a non-recipient one, none, and an AES-GCM file.
- Render: the colour of known pixels.
- Each write: do it, save, open the saved file, check. A stream that fails leaves the document
  unsaved. Redaction: the text is gone from the extracted text and from the file's decoded
  streams. Password: the saved file asks for it. Signing: our check passes, a changed byte fails
  it, and `openssl cms -verify` on the pulled file agrees.
- Office: open, change one thing, save, open again; the other parts of the package are equal.

## Order

1. Proof: both ABIs build; the size per ABI is reported; on a phone, a page renders with the
   right pixels and a password-locked file opens only with its password. **Report to the owner.**
2. Build cache. `core:` pull request with the first contracts and fakes.
3. PDF: reading and text (with outline, links, comments), pages, marks, forms, password, sign,
   redact, export.
4. Certificate-locked files.
5. Office: Word, workbook, slides.
6. Licence notices (`NOTICE`, `CREDITS.md`), EGM review, pull request.

## Proof results (2027-01-02)

| Check | Result |
|---|---|
| Build | arm64-v8a and x86_64 build on CI; arm64-v8a also on the owner's PC (66 minutes with 2 jobs) |
| Size, arm64 | `libartefact.so` 87.9 MB stripped, 41.3 MB compressed |
| Phone (Samsung SM-G990E) | a page renders with the right pixels; a saved copy opens again; a password-locked file opens only with its password |

An APK stores native libraries uncompressed unless `useLegacyPackaging` is set in `app` (a `core:`
change), so the release APK grows by about 88 MB as it stands, or about 41 MB compressed.

