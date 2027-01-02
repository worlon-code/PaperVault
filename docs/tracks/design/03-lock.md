# Plan: app lock and identity check (track 03, first part)

Status: built. Design reviewed with EGM, code reviewed with one EGM reviewer.

## Why

PaperVault has no lock. `LockModule.lock` never locks and `LockModule.identity` always says no, so
saved passwords cannot be shown or copied (issue 28), Drive backups cannot be used, and Settings
says "No app lock set" (issue 22).

## Words used

- **Biometric:** a fingerprint or face the phone has enrolled (`BIOMETRIC_WEAK`).
- **App PIN:** the four digits set in PaperVault. **Screen lock:** the phone's own PIN, pattern or
  password.
- **Fingerprint lock:** the app setting "Fingerprint or face" (J07), on or off.
- **A…, C…, J…:** screen ids in `docs/design/screens.js`, drawn in `docs/design/approved/`.

| Id | Screen | Id | Screen |
|---|---|---|---|
| A01 | Opening | A12 | Wrong PIN |
| A02 | Welcome | A13 | Confirm PIN |
| A03 | Bring your data (track 01) | A14 | Choose a question |
| A06 | Fingerprint lock | A15 | Too many wrong PINs |
| A07 | Enter PIN | C15 | Confirm it is you |
| A08 | Set a PIN | C16 | Answer your question |
| A09 | Security question | J07 | Lock and privacy |
| A10 | Leave the app | J08 | Auto-lock time |
| J01 | Settings | J09 | Confirm to remove PIN |
| J28 | Settings, no lock set | J33 | Confirm before changing the question |

## Scope

Built here: A01, A02, A10; unlocking (A06, A07, A12, A15); PIN set-up (A08, A13); security question
and identity check (A09, A14, C15, C16, J33); lock settings (J07, J08, J09); the real state on J01
and J28. A03 exists already.

Not built here:

- A04 (issue 43), A16 (issue 44), A05 (issue 45).
- The other settings screens. They are the second part of this track, with their own design. J03 to
  J06, J10 and J11 are already built; only J04's dialog changes here.
- Show and Copy of saved passwords (issue 28): a change in `feature-passwords` after this is merged.

Decided by the project owner for the second part: the developer password is a salted slow hash put
into the release build from a GitHub secret and never committed; without it developer mode stays
off; developer tools also require the identity check.

Rules: `docs/plans/behaviour-rules.md` (Lock and privacy), `docs/tracks/03-lock-settings.md`.
Old app, for behaviour: `lib/features/authentication/`, `lib/services/security_question_service.dart`,
`settings_pages.dart` (Lock and privacy).

## Modules

A small `core:` pull request of its own comes first. The track rule says a `core:` change is merged
before a track depends on it; I am not permitted to merge it, so as an exception `feat/03-lock`
merges the core branch into itself and its pull request names the dependency.

| Module | `core:` change |
|---|---|
| `core-model` | `LockProtection(fingerprint, pin)` with `any`; `AppLock.protection`; `FakeLock` |
| `core-ui` | `Route.LockSettings` (J07, opened by settings), `Route.BackupWelcome` (A03, opened by A02) |
| `app` | See "What the app does". `RoutesTest` no longer expects the Welcome placeholder |
| `feature-lock` | Empty stand-ins for what the app newly hosts (A01, first start, the A10 dialog), so the branch behaves as today |

Then, in `feature-lock` (new dependencies already in the version catalog: `androidx.biometric`,
`bouncycastle`; permission `USE_BIOMETRIC` in its manifest):

| File | Holds |
|---|---|
| `LockStore` | One store behind both factories: PIN, question, answer, flags, wrong tries. Takes a key/value store and core-model's `SecretCipher` (`KeystoreCipher("papervault.lock")`), so it is tested without Android |
| `Limiter` | Wrong-try counting and waiting; clock and boot count passed in |
| `LockState` | `AppLock` |
| `Identity` | `IdentityGate`: the pending request and its steps |
| `Biometrics` | The only file that calls `androidx.biometric` |
| `LockScreens`, `PinPad`, `QuestionScreens`, `LockSettings` | The screens |

`feature-settings`: J01 reads `services.lock.protection` (banner, row text, J28 warning), and "Lock
and privacy" opens `Route.LockSettings`. Its J04 dialog is hidden while locked.

Sheets use `VaultSheet` (A14, J08, J33, C15). Dialogs (A10, J09, C16) use a `Dialog` that is not
shown while locked. Both are windows above the app, so an identity check also shows above a sheet
the caller has open.

## Stored data

`SharedPreferences` file `lock`, written with `commit()`. Backup and device transfer are off, and no
backup format holds any of it.

| Value | Form |
|---|---|
| App PIN | Argon2id (19 MiB, 2 passes, random 16-byte salt), then encrypted with the Keystore key |
| Security answer | Trimmed, lower-cased (`Locale.ROOT`), then as the PIN. At least 2 characters |
| Security question | Encrypted with the same key |
| Fingerprint lock | Boolean |
| Wrong tries | For the PIN and for the answer separately: count, wait end (`elapsedRealtime`) and boot count |
| First start seen | Boolean |

Protection is `fingerprint` = the flag, `pin` = a PIN record exists. Neither needs decryption, so
`locked` is right from the moment the object is built. The typed PIN and answer are held only in
`remember` state: never in `rememberSaveable`, `SavedStateHandle`, logs or `toString`. Argon2 runs
off the main thread; the keypad ignores taps meanwhile.

**A record that cannot be decrypted** matches nothing, and the app stays locked.

- App PIN: the keypad is replaced by the screen lock prompt; passing it sets a new PIN (A08).
- Question or answer: counts as set, so replacing it needs the checks for a change (below).
- With neither a screen lock nor the fingerprint lock, there is no way back into the app but
  clearing its data. The same holds for an unreadable answer on a phone with no screen lock and no
  app PIN: it can never be replaced.

## Behaviour

### Locking

- `locked` starts as `protection.any`.
- The lock watches the app's activities itself: going out of sight with none left records
  `elapsedRealtime` and whether the pause is exempt; coming back takes that record away and locks if
  protection is on and the time away reached the limit. No record, no lock. A rotation records
  nothing. `AppLock.paused()` and `resumed()` do nothing here, because with Quick Preview two
  activities' calls cross.
- The limit is `autoLockMinutes` (3 to 30). For an exempt pause it is 10 minutes more, so that a file
  picker or sign-in page left open for hours still locks.
- `exemptNextPause()` marks only the next pause, and only if it starts within 30 seconds of the
  call. Either way the mark is then gone.
- `lockNow()` does nothing without protection. Turning protection on does not lock at once.

### Wrong tries

The app PIN and the security answer each have their own count. A right entry clears only its own
count, wait and doubling; a recognised biometric at the lock screen also clears the PIN's. So
passing the first step of an identity check never gives fresh tries at the answer. The failure is
saved before the screen answers.

- After 5 wrong tries, wait 30 seconds. Each later run of 5 doubles the wait, up to 15 minutes.
- After a reboot, a wait still pending starts again in full.
- "Tries left" (A12) counts to the next wait. A15 shows the wait at the lock screen; C16 and the
  PIN prompts of J07 show the same text in place and take no input until it ends.
- No PIN recovery exists, as in the old app.

### The system prompt

`Biometrics` owns the one prompt.

- It starts only while the activity is resumed, one at a time.
- After a rotation the new activity attaches its callback to the prompt still showing.
- Every request ends: success, error, cancel, or `cancelAuthentication` when the app locks or the
  caller goes away.

Which prompt, by the phone's state (`canAuthenticate`, and `KeyguardManager.isDeviceSecure`):

| Use | Prompt |
|---|---|
| Lock screen, app PIN set | `BIOMETRIC_WEAK`, button "Use PIN" (app PIN) |
| Lock screen, no app PIN | `BIOMETRIC_WEAK \| DEVICE_CREDENTIAL`, so a lockout or a removed fingerprint still leaves the screen lock. Allowed on API 29, our `minSdk` |
| Identity check, fingerprint settings | `BIOMETRIC_WEAK` |
| J33, unreadable PIN | `BIOMETRIC_WEAK \| DEVICE_CREDENTIAL` |

Only a confirmed "none enrolled" or "no hardware" counts as having no biometric. Any other status or
error (busy sensor, lockout, update needed, unknown) **fails closed**: the step is not passed, the
reason is shown, and it can be tried again.

A fingerprint-only lock on a phone that no longer has any screen lock is turned off, with a message.

### Unlocking (A06, A07, A12, A15)

- Fingerprint lock on: A06, and the prompt opens at once. "Use PIN" shows only if an app PIN is set.
  Tapping the mark asks again.
- App PIN only: A07. Four digits, checked on the fourth.
- A15 offers "Use fingerprint" only if the fingerprint lock is on.

### PIN set-up (A08, A13)

Four digits, entered twice; if they differ, start again with a message. The new record is read back
and verified before the old one is replaced.

### Lock settings (J07, J08, J09)

| Action | Needs first |
|---|---|
| Set an app PIN when nothing is set | Nothing |
| Set an app PIN with the fingerprint lock on | The lock screen's prompt (a biometric or the screen lock) |
| Change or remove the app PIN (J09) | The current PIN; or a scan, if the fingerprint lock is on |
| Fingerprint lock on, app PIN set | The current PIN, then a scan |
| Fingerprint lock on, no app PIN | A scan. The row is disabled, with the reason, if there is no biometric |
| Fingerprint lock off | The current PIN or a scan; with no app PIN, the lock screen's prompt |
| Lock time (chips, J08), screenshots switch | Nothing |

A08 and A09 are screens of their own. They are drawn only with a permission J07 gives after the
check, kept in memory and withdrawn when the app locks; without it they go back.

The screenshots switch is `AppSettings.secureScreen`, which the app applies already. "Lock after"
shows only when a lock is set.

### Identity check (`confirm(reason, askSecurityQuestion)`)

Callers today: backups, to a file or to Drive (question asked when saved passwords are included;
Drive upload always asks it) and, after issue 28, Show and Copy (question asked).

1. **First step:** a biometric if the phone has one, whatever the fingerprint lock says (C15, prompt
   over it). Else the app PIN if set. A failed or cancelled step gives false; no other way is offered.
2. **Security question (C16)** if `askSecurityQuestion` is true, or if step 1 had nothing to check
   (decided by the project owner: Drive backups are then guarded by the answer). With no question
   set, A09 sets one first, guarded like a change, and C16 follows.

- True only when every step passed. False at once if the app is locked or another check is open, and
  on cancel, Back, locking, or the caller being cancelled.
- The request lives in the shared object and is drawn by `IdentityHost`, so it survives rotation
  **if the caller's scope does**. `feature-passwords` calls `confirm` from a composition scope, so
  issue 28 must move the call to one that outlives rotation.

### Changing or first setting the question (J07 → J33 → A09, A14)

- Phone has a screen lock: J33, then the prompt. Before Android 11 the screen lock page stops the
  activity, so there the next pause is exempted.
- No screen lock: the app PIN if set. Else, if a question exists, its current answer. Else (first
  set-up) nothing.

A14 lists the old app's seven questions and "Custom question", which adds a question field.

### First start (A01, A02) and leaving (A10)

- A01 covers the app for 700 ms on a cold start that is not locked.
- A02 shows once. "Continue" marks it seen, returns to the start screen and opens A03 on top, so
  "Start fresh" lands on the start screen. Back also marks it seen. If the app was opened for a
  shared file or another asked route, A02 waits for the next ordinary start.
- Back on the start screen shows A10. "Leave" calls `lockNow()` and moves the app to the back.

## What the app does (`core:`, in `MainActivity` and `AppNavigation`)

- Calls `lock.paused()` only when not changing configuration.
- Does not build the navigation before the first unlock of the process. With no lock set, the
  process counts as unlocked.
- Keeps an asked route in saved state until it is followed, so rotating at the lock screen does not
  lose a waiting file.
- While locked, removes the content below from focus and accessibility.
- With a lock set, hides the recents preview (`setRecentsScreenshotEnabled`, Android 13 and later).
- Hosts `IdentityHost`, `LockOverlay`, A01, first start and A10 from `LockModule`.

The overlay draws its own opaque wallpaper and takes every touch. Its Back handler moves the app to
the background and is registered on every resume, after the screens' own, so it is the one that runs.

## Risks and accepted limits

| Risk | Answer |
|---|---|
| Four digits are few | The wait, the Keystore key and Argon2id |
| Whoever knows the screen lock can enrol a finger, then pass an identity check, replace the security question, or open a fingerprint-only lock | Accepted: the phone's owner is trusted. An app PIN keeps the app itself closed to them only while the fingerprint lock is off |
| Any enrolled finger passes an identity check, even with an app PIN only | Accepted, as the old app's rule |
| No biometric and no app PIN: only the answer stands; with no screen lock either, whoever holds the phone first can set the question | Accepted |
| Biometric results are not bound to a Keystore key | Weak biometrics (face) cannot be |
| The lock guards screens, not files | Documents are not encrypted |
| Before Android 13 the recents preview can show the last screen, and a return may show it for one frame | Accepted; the screenshots switch hides the preview |
| A new activity from another track would not be covered | Quick Preview (track 07) reads `locked` itself and shows nothing while locked |

## Alternatives considered

| Choice | Rejected | Why |
|---|---|---|
| `BIOMETRIC_WEAK`, not bound to a key | Strong biometrics with a Keystore key | Would drop face unlock, which the old app allows, and guards no data, since documents are not encrypted |
| Overlay inside the one activity | A separate lock activity | Open screens stay as they are; no second task to leak or skip |
| App PIN of four digits | Longer PIN or password | The approved screens and the old app use four |
| Screen lock as the fallback for biometrics | The security answer | The answer is a second barrier for passwords, not a way in |
| Screens are guarded | Encrypting the documents | Out of scope: files stay readable by other apps by design |

## Tests

JVM, in `feature-lock`, written first:

- Store: PIN and answer verify and refuse; answer case and spaces; a new record that fails to verify
  keeps the old one; unreadable record matches nothing and protection stays.
- Limiter: 5 tries, 30 seconds, doubling and cap; the two counts are independent; survives a rebuild
  from storage; reboot.
- Lock: cold start; under and over the time; exempt pause under and over its limit; exemption used
  once and expiring; resume without a pause; pause, resume, long wait, exempt pause, resume.
- Identity: every path, including no biometric and no PIN with `askSecurityQuestion` false; already
  locked; second caller; lock during a request; non-"none" biometric errors refuse.
- Lock settings: what each action needs, from the table.

`feature-settings`: J01 texts for none, fingerprint, PIN, both.

## Checks on the emulator

Each screen in light and dark against `a-lock.png`, `c-passwords.png` and `j-settings.png`; only
light pictures were saved, so dark is compared with `docs/design/index.html?theme=dark`. Also:
rotate while locked with a file waiting; rotate during an identity check; kill the app during a
wait; process death then reopen (locked, back stack returns); Back after stop, start and rotation
with a sub-screen open; accessibility tree while locked; a sheet open when the lock comes; the screen
lock prompt on a fingerprint-only lock; Argon2 time.

## Order

1. `core:` pull request.
2. Store, limiter, lock and identity with tests.
3. Unlock and PIN screens, then lock settings and question screens.
4. J01, first start, leaving.
5. Emulator comparison, then the pull request.
