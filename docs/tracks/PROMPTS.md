# Start prompts

Give one block to one agent (Claude Code, Codex or another that can run commands), on this PC or in the cloud.
Start a wave only when the pull requests it waits for are merged into `dev-initial`.
Track 00 is done: its block is kept for reference and does not need to be given to anyone.

## 00 Foundation (wave 0)

```text
You are building track 00 (Foundation) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/00-foundation.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/00-foundation (on my PC also your own worktree D:\Repo\PaperVault-00-foundation, build folders and emulator).
3. Check "Start after" (nothing; everything else waits for it). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\00-foundation.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 01 Backups and restore (wave 1)

```text
You are building track 01 (Backups and restore) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/01-backup.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/01-backup (on my PC also your own worktree D:\Repo\PaperVault-01-backup, build folders and emulator).
3. Check "Start after" (00 first pull request (the skeleton); contracts before the screens). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\01-backup.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 02 PDF and document engine (wave 1)

```text
You are building track 02 (PDF and document engine) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/02-engine.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/02-engine (on my PC also your own worktree D:\Repo\PaperVault-02-engine, build folders and emulator).
3. Check "Start after" (00 first pull request). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. You own it and its contracts; you are the only track writing Rust.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\02-engine.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 03 Opening, lock, settings, updates, developer (wave 1)

```text
You are building track 03 (Opening, lock, settings, updates, developer) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/03-lock-settings.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/03-lock-settings (on my PC also your own worktree D:\Repo\PaperVault-03-lock-settings, build folders and emulator).
3. Check "Start after" (00). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\03-lock-settings.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 04 Passwords and locked PDFs (wave 2)

```text
You are building track 04 (Passwords and locked PDFs) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/04-passwords.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/04-passwords (on my PC also your own worktree D:\Repo\PaperVault-04-passwords, build folders and emulator).
3. Check "Start after" (00; 01 for backup and restore buttons). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\04-passwords.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 05 File manager (wave 2)

```text
You are building track 05 (File manager) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/05-files.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/05-files (on my PC also your own worktree D:\Repo\PaperVault-05-files, build folders and emulator).
3. Check "Start after" (00). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\05-files.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 06 Home, library, opening files, notifications (wave 2)

```text
You are building track 06 (Home, library, opening files, notifications) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/06-library.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/06-library (on my PC also your own worktree D:\Repo\PaperVault-06-library, build folders and emulator).
3. Check "Start after" (00; 05 for pickers). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\06-library.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 07 Reader and Quick Preview (wave 3)

```text
You are building track 07 (Reader and Quick Preview) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/07-reader.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/07-reader (on my PC also your own worktree D:\Repo\PaperVault-07-reader, build folders and emulator).
3. Check "Start after" (02 and 04). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\07-reader.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 08 PDF tools and signing (wave 4)

```text
You are building track 08 (PDF tools and signing) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/08-tools.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/08-tools (on my PC also your own worktree D:\Repo\PaperVault-08-tools, build folders and emulator).
3. Check "Start after" (02, 05 and 07). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\08-tools.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 09 Scan and create (wave 3)

```text
You are building track 09 (Scan and create) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/09-scan.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/09-scan (on my PC also your own worktree D:\Repo\PaperVault-09-scan, build folders and emulator).
3. Check "Start after" (02 and 05). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\09-scan.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 10 Word, Excel, PowerPoint (wave 4)

```text
You are building track 10 (Word, Excel, PowerPoint) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/10-office.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/10-office (on my PC also your own worktree D:\Repo\PaperVault-10-office, build folders and emulator).
3. Check "Start after" (02 and 05). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\10-office.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```

## 11 Notes, voice, photos, QR, widgets, languages (wave 3)

```text
You are building track 11 (Notes, voice, photos, QR, widgets, languages) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/11-extras.md and every file they point to (on my PC the repo is D:\Repo\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/11-extras (on my PC also your own worktree D:\Repo\PaperVault-11-extras, build folders and emulator).
3. Check "Start after" (00). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\tracks\design\11-extras.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
```
