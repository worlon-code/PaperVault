# Plan: app lock and identity check (track 03, first part)

Status: design, in EGM review.

## Why

PaperVault has no lock. `LockModule.lock` never locks and `LockModule.identity` always says no, so
saved passwords cannot be shown or copied (issue 28), Drive backups cannot be used, and Settings
says "No app lock set" (issue 22).

## Scope

| In this part | Screens |
|---|---|
| First start | A01, A02, A10 |
| Unlocking | A06, A07, A12, A15 |
| PIN set-up | A08, A13 |
| Security question and identity check | A09, A14, C15, C16, J33 |
| Lock settings | J07, J08, J09, and the real state on J01 and J28 |

A03 belongs to track 01 and exists already; A02 leads to it.

Not in this part. A04, A16 and A05 get their own issues labelled `track-03`:

- **A04** (file access): the permission is declared on `feat/05-files`, not yet in `dev-initial`.
- **A16** (notifications): the app posts no notification yet, so the screen would claim what the
  app does not do.
- **A05** (what's new): there is no release yet; it comes with the update screens.
- **The other settings screens** (J02, J12 to J32 except J28) are the second part of this track,
  with their own design. Decided by the user: the developer password is a salted slow hash put
  into the release build from a GitHub secret and never committed; without it developer mode stays
  off; developer tools also require the identity check.
- **Show and Copy** (issue 28) is a change in `feature-passwords`, made after this is merged.

Rules: `docs/plans/behaviour-rules.md` (Lock and privacy), `docs/tracks/03-lock-settings.md`.
Old app, for behaviour: `lib/features/authentication/`, `lib/services/security_question_service.dart`,
`settings_pages.dart` (Lock and privacy).

## Modules and pull requests

A small `core:` pull request of its own, opened first. I may not merge it, so `feat/03-lock`
merges the core branch into itself and the feature pull request names it as a dependency. It holds
empty stand-ins in `feature-lock` for what the app hosts (A01, A02, the A10 dialog), so it builds
and behaves as today without the rest.

| Module | Change |
|---|---|
| `core-model` | `LockProtection(fingerprint, pin)` with `any`; `AppLock.protection: StateFlow<LockProtection>`; `FakeLock` updated |
| `core-ui` | `Route.LockSettings = "lock/settings"`, `Route.SecurityQuestion = "lock/question"`, `Route.BackupWelcome = "backup/welcome"` |
| `app` | Changes listed under "What the app does"; `RoutesTest` no longer expects the Welcome placeholder |

Everything else is in `feature-lock` and `feature-settings`.

`feature-lock` (new dependencies, already in the version catalog: `androidx.biometric`,
`bouncycastle`; permission `USE_BIOMETRIC` in its own manifest):

| File | Holds |
|---|---|
| `LockStore` | One shared store behind both factories: PIN, question, answer, flags, wrong tries. Pure logic over two small interfaces (key/value, cipher) so it is tested without Android |
| `Limiter` | Wrong-try counting and waiting, clock and boot count passed in |
| `LockState` | `AppLock`: locked, protection, auto-lock, the one-pause exemption |
| `Identity` | `IdentityGate`: the pending request and its steps |
| `Biometrics` | The only file that calls `androidx.biometric` |
| `LockScreens`, `PinPad`, `QuestionScreens`, `LockSettings`, `Panels` | The screens |

`feature-settings`: J01 reads `services.lock.protection` (banner and row text, J28 warning) and the
"Lock and privacy" row opens `Route.LockSettings`. Its raw `Dialog` (J04) is hidden while locked.

## Stored data

`SharedPreferences` file `lock`, written with `commit()`. The app has backup and device transfer
off, and no backup format holds any of it.

| Value | Form |
|---|---|
| PIN | Argon2id (19 MiB, 2 passes, random 16-byte salt), then encrypted with a Keystore key `papervault.lock` |
| Security answer | Trimmed, lower-cased (`Locale.ROOT`), then as the PIN. At least 2 characters |
| Security question | Encrypted with the same key |
| Fingerprint on | Boolean |
| Wrong tries | Count, and the end of the wait as `elapsedRealtime` with the boot count |
| Welcome seen | Boolean |

Protection is `fingerprint` = the flag, `pin` = a PIN record exists. It needs no decryption, so
`locked` is right from the moment the object is built. A record that cannot be decrypted matches
nothing: the app **stays locked**. With fingerprint on, the fingerprint still opens it; with a PIN
only, the screen says the PIN cannot be checked on this phone.

PIN and answer live only in `remember`, never in `rememberSaveable`, `SavedStateHandle`, logs or
`toString`. Argon2 runs off the main thread, and the keypad ignores taps while it runs.

## Behaviour

### Locking

- `locked` starts as `protection.any`.
- `paused()` records `elapsedRealtime`. `resumed()` locks if protection is on and the time away is
  at least `autoLockMinutes` (3 to 30, already in `AppSettings`).
- `exemptNextPause()`: the next pause is not recorded if it starts within 30 seconds of the call.
  That pause uses the exemption up either way.
- `lockNow()` does nothing without protection. Turning protection on does not lock at once.

### Wrong tries

One limiter for PIN and answer, everywhere: unlock, change, remove, identity check. The failure is
saved before the screen answers, so killing the app does not reset it.

- After 5 wrong tries, wait 30 seconds (A15). Each later run of 5 doubles the wait, up to 15
  minutes.
- A right PIN, right answer or recognised fingerprint resets the count.
- After a reboot, a wait still pending starts again in full.
- A12 shows the tries left. No PIN recovery exists, as in the old app.

### Unlocking (A06, A07, A12, A15)

- Fingerprint on: A06, and the system prompt opens at once (`BIOMETRIC_WEAK`, so face works, as in
  the old app). "Use PIN" shows only if a PIN is set. A cancelled or failed prompt stays on A06;
  tapping the mark asks again.
- PIN only: A07. Four digits, checked on the fourth.
- A15 offers "Use fingerprint" only if it is on.
- **Fingerprint-only lock, but the phone has no fingerprint or face any more:** ask for the phone's
  screen lock instead. If the phone has no screen lock either, the app lock is turned off and a
  message says so. Removing a screen lock needs that lock, so this is not a way past it.

### PIN set-up (A08, A13)

Four digits, entered twice. If they differ, start again at A08 with a message. The PIN is read back
and verified before the old one is replaced.

### Lock settings (J07, J08, J09)

| Action | Needs first |
|---|---|
| Set a first PIN | Nothing |
| Change PIN | Fingerprint (if on) or current PIN |
| Remove PIN (J09) | Fingerprint (if on) or current PIN |
| Fingerprint on | A successful scan. Row is disabled, with the reason, if none is enrolled |
| Fingerprint off | A successful scan, or the PIN |
| Lock time (chips, J08), screenshots switch | Nothing |

"Lock after" shows only when a lock is set.

### Identity check (`confirm(reason, askSecurityQuestion)`)

1. **Who:** the fingerprint or face if the phone has one enrolled (C15, system prompt over it). Else
   the app PIN if one is set.
2. **Security question:** C16, if `askSecurityQuestion` is true, **or if step 1 had nothing to
   check** (decided by the user: Drive backups are then guarded by the answer too; the old app asked
   nothing). If no question is set yet, A09 sets it up first, guarded like a change (below), and C16
   then follows.

- It returns true only when every step passed. Cancel, Back, the app locking, the screen going away
  for good, or the caller being cancelled give false.
- One at a time: a second call while one is open gets false.
- The request lives in the shared object, so it survives rotation. `IdentityHost` draws it in the
  app's own window, under the lock overlay.

### Changing or first setting the question (J07 → J33 → A09, A14)

- Phone has a screen lock: J33, then the system prompt with
  `BIOMETRIC_WEAK | DEVICE_CREDENTIAL` (allowed on API 29, which is `minSdk`). The phone's PIN
  screen can stop the activity, so the next pause is exempted.
- Phone has no screen lock: the app PIN if set. Else, if a question exists, its current answer.
  Else (first set-up) nothing.

A14 lists the old app's seven questions and "Custom question", which adds a question field.

### First start (A01, A02) and leaving (A10)

- A01 shows over the app for a moment on a cold start that is not locked.
- A02 shows once. "Continue" marks it seen, returns to the start screen and opens A03 on top, so
  "Start fresh" lands on the start screen. Back on A02 also marks it seen. It does not show over a
  shared file or notification.
- Back on the start screen shows A10. "Leave" calls `lockNow()` and moves the app to the back.

## What the app does (`core:` change in `MainActivity` and `AppNavigation`)

- Calls `lock.paused()` only when `!isChangingConfigurations`, so rotation neither starts the away
  time nor uses up the exemption.
- Does not compose the navigation before the first unlock of the process. Later locks cover it.
- While locked: the content below is removed from focus and accessibility.
- Hosts `IdentityHost`, `LockOverlay`, A01, A02 and A10 from `LockModule`.

The overlay draws its own opaque wallpaper, takes every touch, and its Back moves the app to the
background. It is composed last, so its Back handler wins.

Dialogs and sheets that are windows of their own would show above it. A10, J08, J09, J33, A14, C15
and C16 are therefore drawn inside the app's window (`Panels`). `VaultSheet` and the new-folder
dialog already hide while locked.

A new activity added by another track would not be covered. Only `MainActivity` exists today.

## Security limits, accepted

- A 4-digit PIN is guarded by the wait and the Keystore key, not by its length.
- Fingerprint results are not bound to a Keystore key: weak biometrics (face) cannot be.
- The lock guards the screens. It does not encrypt the documents.
- On a phone with no fingerprint and no app PIN, only the security answer stands, for saved
  passwords and for Drive backups. If the phone also has no screen lock, whoever holds it first can
  set the question.

## Tests

JVM, in `feature-lock`, written first:

- Store: PIN and answer verify and refuse; answer case and spaces; replace keeps the old one if the
  new record fails to verify; unreadable record matches nothing and keeps protection on.
- Limiter: 5 tries, 30 seconds, doubling and cap; survives a rebuild from storage; reboot.
- Lock: cold start; under and over the time; exemption used once and expiring after 30 seconds;
  no protection never locks.
- Identity: each path above, including no fingerprint and no PIN with `askSecurityQuestion` false; cancel; second caller; lock during a request; first set-up.

`feature-settings`: J01 texts for none, fingerprint, PIN, both.

## Checks on the emulator

Each screen in light and dark against `docs/design/approved/a-lock.png`, `c-passwords.png` and
`j-settings.png`. Only light pictures were saved, so dark is compared with
`docs/design/index.html?theme=dark`. Also: rotate while locked, rotate during an identity check,
kill the app during a wait, reopen after process death (locked, and the back stack returns),
TalkBack tree while locked, a sheet open when the lock comes.

## Order

1. `core:` changes.
2. Store, limiter, lock and identity with tests.
3. Unlock and PIN screens, then lock settings and question screens.
4. J01, first start, leaving.
5. Emulator comparison, then the pull request.
