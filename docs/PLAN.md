# Plan

## Decided (2027-01-01)

| Subject | Choice |
|---|---|
| Install | A separate app beside the Flutter one. |
| Moving data | By hand: export backup files from the old app and restore them here. |
| Google project | Its own, `papervault-app` |
| Application ID | `com.worloncode.papervault` (fix it before the Google OAuth client is made) |
| Signing | The same key as the Flutter releases |
| Libraries | Free and open source only |
| Design | New, following Artefact (`references/ARTEFACT.md`) |
| Language | Kotlin app with a Rust engine (confirmed 2027-01-02; not all-Kotlin) |
| PDF and document engine | Artefact's Rust engine, called from Kotlin through UniFFI |
| AI feature | Proposed to leave out: it is switched off in the Flutter app |

## Stages

1. **Backups.** Read and write all three formats, restore passwords, and Google Drive.
   - First proof: files made by the Flutter code from fake data open in Kotlin, and a wrong
     passphrase or a changed byte is refused.
2. **Passwords, library, viewer.** Includes app lock (PIN, biometrics), tabs, reading mode,
   read aloud and Quick Preview.
3. **PDF tools and signing.** Uses the Rust engine in place of Syncfusion PDF. Includes editing
   existing PDF text and pictures.
4. **Word, Excel and PowerPoint.**
5. **Artefact's extras.** Notes, lists, voice memos, mind maps, photo editor, QR, widgets,
   languages.

Details: [stage 1](plans/stage-1-backups.md), [2](plans/stage-2-library-viewer.md),
[3](plans/stage-3-pdf-tools.md), [4](plans/stage-4-office.md), [5](plans/stage-5-extras.md),
[not scheduled](plans/later.md). Screen drawings: [design](design/README.md). [Behaviour rules](plans/behaviour-rules.md).

## Parallel work

12 tracks with branch names and start prompts: [tracks](tracks/README.md).

## Source to port from

`D:\Repo\passwordpdf`, branch `experimental_flutter_upgrade`, version 1.4.0+150. On
2027-01-01 it had uncommitted changes (scanner, image enhancement, update installer,
document edges). Check `git status` there and treat those as part of the app.

## Open

- Engine proof, before stage 2 builds on it: arm64 build on this PC, APK size, and opening,
  encrypting and signing the Flutter app's test files.
- `minSdk`: Artefact uses 29.
