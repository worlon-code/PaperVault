# Track 04: Passwords and locked PDFs

| | |
|---|---|
| Branch | `feat/04-passwords` |
| Folder | `D:\Repo\PaperVault-04-passwords` |
| Builds in | `E:\Repo\PaperVault-build\04-passwords` |
| Emulator port | 5608 |
| Wave | 2 |
| Start after | 00; 01 for backup and restore buttons |
| You may change | `feature-passwords` |
| Screens | 22 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

The password vault, and saved passwords opening locked PDFs by themselves.

**Specification:** `docs/plans/behaviour-rules.md (Locked PDFs, Lock and privacy)`

## Before you start

- You own `PasswordVault`: the viewer, preview and tools tracks call it. Merge its real form early.
- Flutter: `services/password_candidates.dart`, `features/documents/widgets/password_selection_dialog.dart`.

## Done when

- A locked file opens with a saved password without asking; the order of tries has a test.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| C01 | Password list | PasswordManagerScreen |
| C02 | No passwords yet | PasswordManagerScreen |
| C03 | Add password | AddPasswordDialog |
| C04 | Name already used | AddPasswordDialog |
| C05 | Password details | PasswordManagerScreen |
| C06 | Password menu | PasswordManagerScreen |
| C07 | Rename password | PasswordManagerScreen |
| C08 | Delete password | PasswordManagerScreen |
| C09 | Restore an old password | PasswordManagerScreen |
| C10 | Set up encryption key | _EncryptionKeySetupDialog |
| C11 | Saved passwords for a locked file | approved password-conflicts-tools |
| C12 | Enter a new password | PasswordSelectionDialog |
| C13 | Already saved | PasswordSelectionDialog |
| C14 | Password backup menu | PasswordManagerScreen |
| C15 | Confirm it is you | PasswordManagerScreen |
| C16 | Answer your question | security_question_service |
| C17 | Passwords cannot be read | encryption_service, cloud_backup_screen |
| C18 | Same password already saved | AddPasswordDialog |
| E16 | No saved password opens it | approved library-and-pdf |
| E24 | Unlocking by itself | pdf_viewer_screen, password_candidates |
| E25 | Opened with a saved password | pdf_viewer_screen |
| E26 | Wrong password | password_selection_dialog |
