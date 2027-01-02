# Design: track 04, passwords and locked PDFs

Goal: the password vault, and saved passwords opening locked PDFs by themselves. See
`../04-passwords.md`, `../../plans/behaviour-rules.md` ("Locked PDFs", "Lock and privacy") and
screens C01 to C18, E16, E24 to E26 in `../../design/`.

## What other tracks provide, and what that means today

`dev-initial` holds contracts for things that are not built yet. A control that depends on one of
them is not shown.

| Needs | Owner | Today on `dev-initial` | In this branch |
|---|---|---|---|
| `IdentityGate.confirm` | 03 | always answers no | Show, Copy and old-password copy are written but hidden by one constant, `IDENTITY_CHECK_READY = false` |
| Password backup and restore screens | 01 | placeholder | no cloud button, no Backup button (C14), no "Restore a backup" on C17 |
| `PdfEngine.open` | 02 | throws `UnsupportedOperationException` | the unlock screen calls the contract; nothing on `dev-initial` opens that screen yet |
| Viewer | 07 | placeholder | E25 is only the message `Unlocked with "name"`; the viewer behind it is track 07 |

Each row is also a GitHub issue labelled `track-04`.

Not built, on purpose:

- **C10, "Set up encryption key".** Passwords are locked by the Android Keystore (`SecretCipher`).
  There is no key for the person to type, so the screen would do nothing.
- **"No password" on C11.** The screen is only reached for a file that needs a password, so
  answering with none can never open it.

## The vault (`PasswordVault`)

`PasswordsModule.vault(context, database, cipher)` returns `RoomPasswordVault`, built on
`PasswordDao`, `DocumentDao` and `SecretCipher`. No schema change.

- Values and tags are stored only as `SecretCipher` output. Tags are joined with a line break
  before locking (a tag cannot hold one: the field is a single line split at commas).
- Nothing is logged. No value appears in an exception message or a `toString`.
- Writes run one at a time (a mutex), so that "name taken" and "already saved" cannot race.
- `add`: a used name answers `NameTaken`; then a value equal to a readable saved one answers
  `AlreadySaved(name)`; if the cipher throws, `Unavailable` and nothing is written.
- `import`: keeps name, date, favourite and tags. A used name becomes `name (2)`, `name (3)`...
  Nothing is overwritten. Which entries to bring in is track 01's review screen.
- `rename`: another row's name answers `NameTaken`.
- `change` and `restoreOld`: the value being replaced goes to history; only the newest five are
  kept. Changing to the same value writes nothing. `change` answers `AlreadySaved` if another row
  holds the value. `restoreOld` does not (the person chose that exact version).
- `readable` is false when the cipher cannot read the row. Such a row is never a candidate.
- `remember(file, password)`: one row per path in `file_passwords`, with the file's name and
  SHA-256. If the file cannot be read, the hash is left empty.
- `candidatesFor(file, given)`: this file's remembered password (looked up by path, then content
  hash, then name), then `given`, then favourites, then every other one; empty ones and repeats
  left out (`passwordOrder` in `core-model`). The file is hashed only when the path is unknown.

## Screens

Routes, all inside `passwordsGraph`: `passwords` (tab), `passwords/item/{id}`, and the
answering screen `unlock?path={path}`.

| Screen | Built as |
|---|---|
| C01 | search by name or tag; chips All, Favorites, then each tag; rows with star and a menu button; Add |
| C02 | empty state with "Add password" |
| C03, C04, C18 | add sheet; "A password with this key name is already saved." and "This password is already saved as ..." dialogs; "Passwords do not match" under the field |
| C05 | hidden value, favourite in the top bar, tags, history with restore; Show and Copy when the identity check exists |
| C06 to C09 | menu sheet, rename, delete and restore-old dialogs |
| C15, C16 | drawn by track 03 inside `IdentityGate.confirm(reason, askSecurityQuestion = true)` |
| C17 | when any row is unreadable: a warning with the count above the list, and those rows say they cannot be read. Saving stays on; the approved "Saving is off until you restore" needs restore, which does not exist yet, and blocking saves with no way back would leave the vault unusable |
| E24 | tries every candidate, showing "n of total" |
| E16 | typed password, "Save this password" and "Name it", "Choose a saved password" |
| C11 | saved passwords by name and date, "Enter a new password", "Cancel" |
| C12, E26 | password sheet; a wrong one says "That password does not open this file" |
| C13 | typed password already saved: use it, or change what was typed |

Sheets and dialogs are not drawn while the app is locked, as `VaultSheet` already does.
Secret fields are masked, with autocorrect off and a password keyboard. A typed secret lives in a
`ViewModel`, never in saved instance state.

## The unlock screen

A caller that gets `NeedsPassword` asks `Request.UnlockFile(path)` and gets back a password
that opens the file, or null if the person backed out. The screen:

1. Tries `candidatesFor(path)` in order with `PdfEngine.open(path, candidate)`, closing each
   document at once. A caller may already have tried them; trying again is harmless, and it
   means a caller that only asks still follows the rule.
2. On the first that opens: `remember`, show `Unlocked with "name"` when it is a saved one,
   answer.
3. If none opens: E16. With nothing saved, E16 leaves out "Your saved passwords did not open it"
   and "Choose a saved password".
4. A typed password (trimmed, as the Flutter app does) is saved only after it opens the file.
   With "Save this password" on, a name is required. A used name is said and the screen stays;
   a value already saved shows C13; an unusable phone key says it could not be saved and opens
   the file anyway.
5. `WrongPassword` or `NeedsPassword` means wrong password. Any other failure (damaged file,
   certificate lock, no engine) says the file could not be opened and offers only Back.

The order and state changes are in a plain class, `UnlockFlow`, which takes "does this open the
file" as a function, so that it is tested without the engine. The `ViewModel` only holds it.

## Data

No new tables. `passwords`, `password_history`, `file_passwords` from `core-data`.
Deleting a password does not clear what `file_passwords` remembers for a file, as in the Flutter
app; `DocumentDao` has no call for it. Raised as an issue.

## Tests (JVM unit tests, made-up data only)

Fake DAOs and a fake cipher in the test source set.

- order of tries: file, given, favourites, others; duplicates and unreadable rows left out
- lookup by path, then hash, then name (a renamed and moved temporary file)
- add: name taken, already saved, cipher failure writes nothing; values not stored in clear
- import never overwrites; history keeps five; restore-old swaps correctly
- list filtering and the add form's checks
- `UnlockFlow`: auto-open, all fail, wrong typed password is not saved, name taken, already
  saved, other failure

## Dependencies

None added. `feature-passwords` already has `core-ui`, `core-data` and JUnit.

## Order

Vault and its tests first (other tracks call it), then the unlock screen, then the manager
screens.

## Not checked

No emulator in this work: no screen is compared with its picture, and the Keystore, Room on a
device and the keyboard behaviour need a device check.
