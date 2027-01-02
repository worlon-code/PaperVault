# Track 04 handover (2027-01-02)

For an agent that starts from nothing. Read `04-passwords.md` (the design), `../04-passwords.md`
(the track), `../README.md` (rules) and the issues labelled `track-04`.

## Where it stands

Merged into `dev-initial`: #26 (vault, list, detail, unlock screens), #38 (stale tests),
#39 (unlock answers never reach saved state, #31), #40 (delete forgets remembered copies, #33).

Open:

- #48, `core/backup-unreadable`: the backup half of #29. Check its CI, then it is ready for review.
- #42, `fix/passwords-review` (draft, another agent's): three review fixes, and it updates the
  "what other tracks provide" table in the design, which is out of date on `dev-initial`.
- #46, `feat/07-reader` (draft, another agent's): the viewer asks `Request.UnlockFile` (#30).

## What does not work yet

- **The identity check refuses everything.** `LockModule.identity` (track 03) always answers no,
  so Show and Copy are hidden (`IDENTITY_CHECK_READY = false` in `DetailScreen.kt`, #28), and
  password backup, password restore and every Drive backup stop at "Authentication required".
  So #48 cannot be tried on a phone until that check is built.
- The Passwords screens have no Backup button (C14) and no "Restore a backup" on C17 (#29).

## Tested and not tested

Tested: JVM unit tests, in CI (`test lintDebug assembleDebug`). #48's `core-backup` and message
tests passed locally.

Not tested: nothing was run on a phone or emulator. No screen was compared with its picture
(C01 to C18 without C10, E16, E24 to E26). The device tests (`RoutesTest`, `NavigatorTest`,
`DataTest`) were not run, and CI does not compile them. The Keystore, Room on a device, the
keyboard and real Drive are unchecked. #48's fixes after review were not reviewed again.

## Next steps, in order

1. #48: check CI, review, merge.
2. #42: review, merge.
3. The rest of #29: a cloud button on the list (C14) and "Restore a backup" (C17) that open
   track 01's backup and restore. Its graph has only `backup` and `backup/welcome`.
4. When track 03's identity check is merged: remove `IDENTITY_CHECK_READY` (#28), then try
   backup and restore, with one unreadable password too (#29, #13).
5. On an emulator: compare the screens and run the device tests (#47). Close #31, #33 and #34
   only if they pass; the owner asked to leave them open until then.
6. After #46 is merged: check opening a locked PDF on a device (#30).

## Open decisions (the owner's)

- Must a password that is showing be hidden again when the app locks? (#28)
- What restore does with unreadable rows: `import` never overwrites, so the same name arrives as
  "name (2)". And C17's "Saving is off until you restore": saving stays on today. (#29)
- The screens that differ from the approved pictures: the table in #26.
- #48 changes a rule: a Drive backup that left a password out deletes no older backup, so more
  than 3 can pile up.

## Working without an Android SDK

A cloud session cannot download it (Google's host is blocked): CI is the build. For logic tests,
point a temporary Kotlin JVM Gradle project at the `src` folders of the pure modules; Maven
Central may answer 429 for a while.
