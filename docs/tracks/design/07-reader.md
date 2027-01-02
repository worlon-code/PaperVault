# Design: track 07, the reader

Goal: open a PDF fast, read it, find in it and get out of it, including from another app. See
`../07-reader.md`, `../../plans/behaviour-rules.md` ("Locked PDFs") and screens B42 to B50 and
E01 to E25 in `../../design/`.

Only `feature-reader` changes. The engine is used through `core-model`. No new library: the module
now declares `activity-compose` and `core-ktx`, which the app already ships.

## What is built, and what is not

| Screens | State |
|---|---|
| E01, E03, E04, E05, E07, E08, E09, E11, E12, E15, E20, B42, B43, B47, B49, B50 | Built |
| E02 | Built without "File info" (screen B35 belongs to another track and has no route) |
| E06, E22 | Built |
| E17 | Built without "Mark up": the engine has no marks yet (#24) |
| E18 | Comments are listed; no reply or new comment (no engine contract) |
| E24, E25 | Already drawn by track 04's unlock screen, which the viewer opens for a locked file |
| B48 | Built without "Saved passwords": the chooser (C11) is reached only through the app's navigation |
| E10 | The message is built; "Try to repair" is not (no engine contract) |
| E13, E23 | Not built: the contracts do not say whether a form is XFA |
| E14 | Not built: ordering tools by use needs track 08 to say which tool was used |
| E19, E21 | Not built: no engine contract to add a comment, text or picture |
| J24 | Not built: Settings (another track) has no way to it |

Sign, Fill, All tools and Remove password go to `Route.tool(...)`, which track 08 owns.

## Where this differs from the approved pictures (needs the owner's yes)

- The viewer menu (E02) also has "Pages" and "Attached files": E05 and E06 have no button in the
  pictures.
- The View sheet (E20) also has the "Dark reading" switch: E15 shows dark reading but no way into
  it from the viewer.
- Quick Preview shows "Unlock PaperVault first" with "Open PaperVault" while the app lock is on.
  The activity cannot show the lock screen itself, so with the lock on, a file from another app
  opens only after PaperVault has been unlocked.

## Opening

- `File(path)` missing: *not found* (E11). `DamagedFile`: E10. `EngineFailed` (the file is there
  but cannot be read): "This file cannot be read", laid out as E11. `NeedsCertificate` and
  `UnsupportedLock`: their own message.
- **Locked, in the app:** on `NeedsPassword` the screen calls `Request.UnlockFile(path)` (#30).
  Track 04's screen tries the saved passwords (E24), says which one opened it (E25), asks when
  none does (E16) and remembers the one that worked, so the reader does none of that again. A
  backed out answer leaves a locked state with "Enter password".
- **Locked, from another app:** that activity cannot reach track 04's screen, so
  `openWithSaved(engine, vault, path)` (plain Kotlin) tries
  `vault.candidatesFor(path)` in order. Only `WrongPassword` and `NeedsPassword` move on to the
  next; any other error stops; cancellation is passed on. What opens it is `remember`ed (never
  `add`ed). None: the card's own password field (B48).
- Passwords are never in state that Android saves, in a log or in a message.

`ReaderModel` (a `ViewModel`) owns the `PdfDocument` and closes it when cleared; a document that
arrives after clearing is closed at once. Opening is recorded in `LibraryStore.opened`, not for
files from another app. Adding an On Phone file to the library when it is opened belongs to the
file manager (tracks 05 and 06).

## Drawing pages

- A `LazyColumn` of pages (Continuous), or a pager (Single page, Two pages). Only visible pages are
  drawn. Bitmaps live in an `LruCache` limited to a sixth of the heap.
- Zoom 1x to 5x by pinch or double tap. It widens the layout, so that the page scrolls both ways.
  The page is drawn again once the zoom rests, never wider than 2400 px or more than 6 million
  pixels (`renderWidth`, tested); past that it is scaled up.
- Dark reading inverts the drawn pixels on screen only.
- A page that fails to draw shows a message in its place.
- Sticky notes are not drawn by the engine: `Text` comments get a marker on the page.

## Reading

- **Place:** `PlaceStore` keeps the page and the user's bookmarks per path. A document reopens at
  its page with "Continued at page N" and "First page" (E09).
- **Links:** a link to a page jumps. Web and mail links show the address and ask first; other
  schemes are not opened.
- **Find:** pages are searched one by one off the main thread; the count grows while it runs, and
  a new word cancels the old search.
- **Selected text:** hold selects the word; two handles stretch it on that page. Copy and Translate
  need the file's permission to copy. Translate hands the text to the translation app the user
  picks.
- **Read aloud:** Android's `TextToSpeech`, paragraph by paragraph from the current page, long
  ones split to the engine's limit (`<queries>` for `TTS_SERVICE` in the module manifest). It cannot
  seek by time, so "15 s" moves by the text that time would take (about 14 characters a second at
  1x). It stops when the screen is left or the app goes to the background.
- **Tabs (B42):** the last 12 documents opened, kept in `SettingsStore`. The route without a path
  shows them; "+" goes to the library.

## Writing, and what leaves the app

The reader never changes the open file and never calls `PdfDocument.save`.

- **Save and Share** use the file's bytes as they are: a locked file stays locked. After a first
  save, "Save" writes to the same copy with `Conflict.Replace`.
- **These write or hand out unlocked content of a locked file**, so each warns first and does
  nothing on Cancel: saving or sharing an attachment ("Save all" too), exporting highlights,
  printing, Copy (the clip is also marked sensitive), Translate and Read aloud (the text goes to the
  phone's speech app).
- Print draws the pages as pictures straight into the file descriptor Android's print service
  gives, with no temporary copy (the service cannot take a password). Android holds every drawn
  page until the file is written, so long files are drawn smaller and one print takes up to 400
  pages.
- `canPrint` and `canCopy` hide Print, and Copy, Translate and Export.
- Share and Open with go through a `FileProvider` of this module (`ReaderFiles`, its own class
  because `feature-backup` already declares one): not exported, one read grant per file, no
  `root-path`. A file outside the declared places (an SD card) is copied to `cache/reader/out`
  first. That folder is emptied of day-old files when a document or a preview is shown. A partial
  file is deleted on failure or cancel.
- Dialogs are drawn inside the window (not `Dialog` windows), so the app lock covers them.
- Every call that opens another app calls `lock.exemptNextPause()`.

## From another app (B43 to B50)

`QuickPreviewActivity` (declared in this module's manifest) takes `ACTION_VIEW` of
`application/pdf` with a `content:` address. It is a card 84% high over the caller, dimmed and
blurred from Android 12; drag the header down 110 dp to close, up to open fully. "Open" shows the
reader full screen in the same activity, without the tool buttons (they need the app's
navigation). The activity has its own small `NavHost` with core-ui's `saveTargetGraph`, for "Save
a copy", and a `MessageHost`.

- The file is copied to `cache/reader/incoming/<random>/<name>`, as it is (a locked file stays
  locked), never more than half the free space or 1 GB, and removed if the copy fails or, after a day, at the
  next start. No place, tab or recent entry is kept for such a copy.
- A file whose bytes are already in the library (same size, then same content as an item's
  `sourcePath`) opens that file instead.
- **Refused:** any scheme but `content:` (a `file:` address could point at PaperVault's own
  private files), and any provider of PaperVault itself: the authority, with a `user@` prefix
  stripped, is resolved with `PackageManager`, and our own package is refused. The sender's file
  name is only a label: path characters are removed.
- The app lock: the activity calls `lock.resumed()` and `lock.paused()` like the main one, and
  shows and tries nothing while locked, on the "where to save" screens too. "Secure screen" is set before the first frame.
- The password typed in B48 opens the file and is `remember`ed for it; it is not saved to the
  vault.

## Tests

JVM unit tests (no device): the saved-password order and its failures with `FakePdfEngine` and
`FakeVault`; tabs, place and bookmarks; render size; find order; read-aloud skips; highlight
export; accepted incoming addresses, file names and the copy. Screens and the activity cannot be
run without an emulator: none is compared with the approved pictures.
