# Stage 1: backups and restore

**Goal:** someone with the old app's backups, local or on Google Drive, gets everything back.
**Screens:** A03, D01 to D19. **Formats:** `../BACKUP-FORMATS.md`.

## Features

- Open, check and write `PWDBAK`, `DOCSETV1` and `PPDFCLOUD`.
- Restore passwords with the review table: import, skip, rename; never overwrite.
- Restore documents and settings: add missing, choose, or replace with undo.
- Restore signatures (`.p12`, certificate, drawn) and keep them locked to the phone key.
- Google Drive: connect, list (old and new app), back up, verify, keep three, delete, disconnect.
- Refuse a wrong passphrase, a changed file and hostile key-derivation settings.

## Steps, in order

1. **Project.** Gradle with Kotlin and Compose, app ID `com.worloncode.papervault`, modules
   `app` and `core-backup` (plain Kotlin, no Android, so it tests fast).
   `android.builder.sdkDownload=false`. Builds on E: (`../BUILD.md`).
2. **Test files.** Write backups with the Flutter app's own code from made-up data. Include a
   wrong passphrase, one changed byte and old Drive names. Only made-up data goes in the repo.
3. **Readers, test first.** AES-256-GCM from `javax.crypto`; Argon2id from a free library
   (candidate: Bouncy Castle; check it matches the test files and measure time on a phone).
4. **Writers.** The old app must be able to read what we write; test that both ways.
5. **Storage.** Room database for passwords, library, recents, signatures. Passwords encrypted
   with an Android Keystore key.
6. **Restore logic** for passwords, library and settings, with the rules in the format notes.
7. **Google Cloud** (user): Android OAuth client in the same project, package above, release
   SHA-1, and one for the debug key used in testing.
8. **Drive** through Google's authorisation API and the Drive REST calls, scope `drive.appdata`.
9. **Screens** D01 to D19 and A03, after they are approved.
10. **GitHub Actions:** test every push; build and sign on pull requests to `main` using the
    four secrets.

## Done when

- All test files open, and each bad file is refused, in automated tests.
- On the emulator: a Drive backup made by the old app restores in PaperVault.
- A backup made by PaperVault restores in PaperVault and in the old app.

## Risks

- The new app may not see the old app's Drive folder. Test at step 7, before building screens.
- Restored file paths can point at files the new app cannot read; show them as missing.
- A document's `encryptedTags` may be locked to the old phone key (not yet checked).
- Password history is not in the backups.
