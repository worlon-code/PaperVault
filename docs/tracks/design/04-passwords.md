# Design: track 04, passwords and locked PDFs

Goal: the password vault, and saved passwords opening locked PDFs by themselves. See
`../04-passwords.md`, `../../plans/behaviour-rules.md` ("Locked PDFs", "Lock and privacy") and
screens C01 to C18, E16, E24 to E26 in `../../design/`.

## What other tracks provide, and what that means today

Some things this track leans on belong to other tracks. As `dev-initial` stands now:

| Needs | Owner | Today on `dev-initial` | Here |
|---|---|---|---|
| `IdentityGate.confirm` | 03 | always answers no | Show, Copy and old-password copy are written but hidden by one constant, `IDENTITY_CHECK_READY = false` |
| Password backup and restore screens | 01 | built (`feature-backup`); saved-password backup and restore ask the identity check, so both are refused today | the Passwords screens do not link to them yet: no cloud button, no Backup button (C14), no "Restore a backup" on C17 (#29) |
| `PdfEngine.open` | 02 | built (the Rust engine in `engine`) | the unlock screen calls the contract; nothing on `dev-initial` opens that screen yet |
| Viewer | 07 | placeholder | E25 is only the message `Unlocked with "name"`; the viewer behind it is track 07 |

Each row is listed in the pull request as work for later, to be filed as a GitHub issue.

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
- Writes to the vault run one at a time (a mutex), so that "name taken" and "already saved"
  cannot race.
- `add`: a used name (exact match, case kept) answers `NameTaken`; then a value equal to a
  readable saved one answers `AlreadySaved(name)`.
- `import`: keeps name, date, favourite and tags. A used name becomes `name (2)`, `name (3)`...
  Nothing is overwritten. Which entries to bring in is track 01's review screen.
- `rename`: another row's name answers `NameTaken`.
- `change` answers `AlreadySaved` if another row holds the value, and writes nothing for the same
  value. `change` and `restoreOld` write in this order: the current value into history, then the
  new one into the row, then old history beyond the newest five is removed. A stop between two
  steps can leave an extra history row and never loses a value, so no transaction is needed.
  `restoreOld` of a version that cannot be read does nothing. The restored version stays in
  history, as in the Flutter app.
- If the cipher cannot lock (`add`, `import`, `change`), the answer is `Unavailable` and nothing
  is written. `remember` never throws: a failure there must not undo an unlock.
- `readable` is false when the cipher cannot read the row. Such a row is never a candidate.
- `remember(file, password)`: one row per path in `file_passwords`, with the file's name and
  SHA-256 (`null` if the file cannot be read).
- `candidatesFor(file, given)`: this file's remembered password (looked up by path, then content
  hash, then name), then `given`, then favourites, then every other one; empty ones and repeats
  left out (`passwordOrder` in `core-model`). The file is hashed only when the path is unknown;
  with no hash, the hash lookup is skipped.

The unlock screen needs names and single values to *use*, not to show. `RoomPasswordVault` also
implements an interface internal to this module, `UnlockVault`: `tries(file)` (each candidate
with the saved name that holds it, if any) and `useValue(id)`. Neither puts a value on screen or
on the clipboard, so neither asks `IdentityGate`; `reveal` stays the only way to see one.

## Screens

Routes, all inside `passwordsGraph`: `passwords` (tab), `passwords/item/{id}`, and the
answering screen `unlock?path={path}`.

| Screen | Built as |
|---|---|
| C01 | search by name or tag; chips All, Favorites, then each tag; rows with star and a menu button; Add |
| C02 | empty state with "Add password". The approved line "Tap + to add a password" is left out: the screen has no + button |
| C03, C04, C18 | add sheet; "A password with this key name is already saved." and "This password is already saved as ..." dialogs |
| C05 | hidden value, favourite in the top bar, tags, history with restore; Show and Copy when the identity check exists |
| C06 to C09 | menu sheet, rename, delete and restore-old dialogs |
| C15, C16 | drawn by track 03 inside `IdentityGate.confirm(reason, askSecurityQuestion = true)` |
| C17 | when any row is unreadable: a warning with the count above the list, and those rows say they cannot be read. Saving stays on; the approved "Saving is off until you restore" needs restore to be reachable from here and to get past the identity check, and blocking saves with no way back would leave the vault unusable |
| E24 | "n of total", with "Choose a saved password", which stops trying and shows C11 |
| E16 | shown when every candidate failed: password, "Save this password", "Name it", "Open". No "Choose a saved password": each one has just been tried, so picking one could not work |
| C11 | saved passwords by name and date, "Enter a new password", "Cancel" |
| C12, E26 | the same form as a sheet over C11, with "Back to saved passwords"; a wrong one says "That password does not open this file" |
| C13 | the typed password is already saved (possible when trying was stopped): use it, or change what was typed |

The add form refuses: a blank name, an empty password, and two passwords that differ
("Passwords do not match"). Names and tags are trimmed; blank and repeated tags are dropped;
a saved password is kept exactly as typed.

`VaultField` cannot mask, so the module has its own `SecretField` (masked, eye button,
autocorrect off, password keyboard). Its dialogs, like `VaultSheet`, are not drawn while the app
is locked. A typed secret lives in a `ViewModel`, not in saved instance state.

## The unlock screen

A caller that gets `NeedsPassword` asks `Request.UnlockFile(path)` and gets back a password
that opens the file, or null if the person backed out. The screen:

1. Tries each candidate in order with `PdfEngine.open(path, candidate)`, closing each document
   at once. A caller may already have tried them; doing it again costs time on a large vault,
   and means a caller that only asks still follows the rule. Back cancels it
   (`CancellationException` is passed on, never caught).
2. On the first that opens: `remember`, show `Unlocked with "name"` when it is a saved one,
   answer.
3. If none opens: E16. With nothing saved, E16 leaves out "Your saved passwords did not open it".
4. A typed password is tried exactly as typed, then without leading and trailing spaces if that
   differs (the Flutter app trims, and spaces can be part of a PDF password). It is saved only
   after it opens the file. With "Save this password" on, a name is required. A used name is
   said and the screen stays; a value already saved shows C13; an unusable phone key says it
   could not be saved and opens the file anyway.
5. Whatever opened the file is remembered for that file, also with "Save this password" off, as
   the behaviour rules say ("A password that opened a file is remembered for it"). The switch is
   only about the saved list.
6. `WrongPassword` or `NeedsPassword` means wrong password. Any other failure (damaged file,
   certificate lock, no engine) stops, says the file could not be opened and offers only Back.

The order and state changes are in a plain class, `UnlockFlow`, which takes "does this open the
file" as a function, so that it is tested without the engine. The `ViewModel` only holds it.

A try that is left behind (the person goes to another sheet while it runs) changes nothing. Writes
run in a `ViewModel` scope, so that turning the screen does not cut them off. An old version the
phone key cannot read offers no restore.

## Data

No new tables. `passwords`, `password_history`, `file_passwords` from `core-data`.
Deleting a password also removes every `file_passwords` row that holds it or one of its kept old
values (the last five), unlike the Flutter app (#33), except where another saved entry still holds
that value, now or as a kept old one. A value the phone key cannot read cannot be
matched, so its copies stay. Every row is locked, so this reads them all; it needs
`filePasswords` and `forgetPassword` on `DocumentDao` (their own `core:` pull request).

## Tests (JVM unit tests, made-up data only)

Fake DAOs and a fake cipher in the test source set.

- order of tries: file, given, favourites, others; duplicates and unreadable rows left out
- lookup by path, then hash, then name (a renamed and moved temporary file)
- add: name taken, already saved, cipher failure writes nothing; values not stored in clear
- import never overwrites; history keeps five; restore-old swaps correctly
- list filtering and the add form's checks
- delete also forgets the files that remembered that password or an old one, unless another
  entry holds it
- a save from an add sheet that was dismissed changes nothing on the next one
- `UnlockFlow`: auto-open, all fail, wrong typed password is not saved, name taken, already
  saved, other failure

## Alternatives considered

- **Answer the caller with "opened" and let it call `candidatesFor`**, so that no password passes
  through navigation. Rejected: `Route.Unlock` already promises the password.
- **Transactions for history.** `core-data` offers no transaction call for these DAOs; the write
  order above makes one unnecessary.
- **Matching files by path only.** Simpler, but a renamed or moved file would be asked for again.

## Risks

- `Navigator.answer` puts the answered password in the caller's `savedStateHandle` until the
  caller reads it, so Android can hold it in the saved state bundle for that moment. This is
  track 00's contract; a separate `core:` pull request keeps it in memory instead (#31).
- `FakeVault`, which other tracks test against, does not answer `AlreadySaved` from `change`;
  fixed by a separate `core:` pull request (#34).
- Hashing a very large file delays the first try and the answer by a moment.

## Files

All under `feature-passwords/src/`; `passwords/` is `main/kotlin/com/worloncode/papervault/feature/passwords/`.

- modify `passwords/PasswordsModule.kt`, `passwords/PasswordsGraph.kt`, `main/res/values/strings.xml`
- create `passwords/RoomPasswordVault.kt` (with `UnlockVault`), `passwords/Forms.kt` (list
  filtering and form checks), `passwords/UnlockFlow.kt`, `passwords/UnlockScreen.kt`,
  `passwords/ListScreen.kt`, `passwords/DetailScreen.kt`, `passwords/Parts.kt` (secret field,
  dialog, rows), `main/res/drawable/passwords_eye.xml`, `passwords_star.xml`, `passwords_lock.xml`, `passwords_undo.xml` (prefixed, as are the strings, because modules' resources are merged)
- create `test/kotlin/.../passwords/`: `Fakes.kt`, `RoomPasswordVaultTest.kt`, `FormsTest.kt`,
  `UnlockFlowTest.kt`

## Dependencies

None added. `feature-passwords` already has `core-ui`, `core-data` and JUnit.

## Order

1. Vault and its tests (other tracks call it). Checkpoint: `:feature-passwords:test` passes.
2. `UnlockFlow`, its tests, and the unlock screen. Same checkpoint.
3. Manager screens. Checkpoint: `test lintDebug assembleDebug`.

## Not checked

`app/src/androidTest/.../RoutesTest.kt` still expects the placeholder on the Passwords tab. It is
outside this track's folder and CI does not run it.

No emulator in this work: no screen is compared with its picture, and the Keystore, Room on a
device and the keyboard behaviour need a device check.
