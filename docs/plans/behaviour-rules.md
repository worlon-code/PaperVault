# Rules the Flutter app follows that no picture shows

Found by the egm reviews of 2027-01-02. File names are in the `passwordpdf` repo. The password
gate, restore defaults, backup file names and passphrase lengths were checked in the code; **check
the others there when you build them.**

## Lock and privacy (stage 2)

- Showing or copying a saved password, old ones too, needs biometrics (if the phone has them) and
  then the security answer; the question is set up then if missing. No PIN recovery exists.
- Auto-lock is skipped once, for 30 seconds, while a file picker, print, share or Google's
  consent screen is open (`app_lock.dart`).
- Files and notification taps wait behind the lock; the lock covers the open screens. Confirming
  "Leave" locks on return.
- The Flutter lock screen does not stop PIN tries after five. **Proposed:** make it wait (A15).
- Android backup and device transfer of app data are off (`data_extraction_rules.xml`).
- Logs strip PINs, passwords, secrets and tokens before saving.

## Locked PDFs (stage 2 and 3)

- Try the password saved for the file, then the one it was opened with, then every other saved
  password, before asking anyone (`password_candidates.dart`). Keep this everywhere a locked PDF
  is opened: viewer, Quick Preview, merge, compress, ZIP and other batch work.
- A typed password can be saved only after it opens the file. A name already used, or a password
  already saved, is said so.

## Saving and moving (all stages)

- Saving a new or changed document offers two places: **app library** or **phone**. Backup files
  still offer "Save to device" or "Share".

## Security question (flutter issue 7)

- Changing or resetting the question needs the fingerprint or phone PIN first (J33). The Flutter
  app sets a new one without any check (`settings_pages.dart`, "Security question" row).

## Files and passwords (stage 2)

- A password that opened a file is remembered for it (path, content hash, name) and tried first,
  then favourites. No backup holds this.
- My Library rename, move and folders change only the library, never files on the phone. The
  file manager does change the phone. Make the difference visible.
- Opening a file on On Phone also adds it to the library. A file from another app that is already
  in the library opens that copy.
- Synced folders refresh at app start, every 10 minutes and on opening the library; new files get
  a dot, missing ones are shown struck through and dropped on leaving the folder.
- Filters also hide folders with nothing that matches. Choosing the same sort again reverses it;
  sort and grid or list are remembered.
- Choosing folders disables Share and hides "Also delete from this phone".

## Incoming files and notifications (stage 2)

- Accepted: PDF, Word, Excel, CSV, TSV, several at once. The Flutter app also accepts images and
  text but does nothing useful with them: decide.
- Notifications for export and compression progress, done and failed, and "file already exists".

## Updates (stage 2)

- Download only over HTTPS from GitHub, SHA-256 required, automatic check at most every 7 days,
  old APKs removed, system installer as fallback. A required update cannot be dismissed.

## Tools (stage 3 and 4)

- Before a change, warn when a signature will break, XFA will be dropped or the file is over
  100 MB. Hide tools that cannot work on the open file.
- Merging and redaction lose things; say what before doing it.
- Office files over 25 MB go to another app. Saving a file that came from another app makes a
  copy, and later saves update that copy.

## Needs your decision

- Artefact lets the user arrange the viewer's tool bar; your approved design arranges it by use.
  Only the automatic one is drawn.
