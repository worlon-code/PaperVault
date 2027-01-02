# PaperVault

Native Android (Kotlin) rewrite of the Flutter app in `D:\Repo\passwordpdf`. Read
`docs/PLAN.md` first, then `docs/BACKUP-FORMATS.md` before touching backup code.

## Builds and tools: E: only (on the user's PC)

A cloud agent sets up its own machine; the rules in this section do not apply there.

- D: holds source code only. No builds, downloads, caches or temporary files on C: or D:.
- Dot-source `tool/env.ps1`, copy the source with `tool/sync.ps1`, and build in
  `E:\Repo\PaperVault-build\<track>\src` (`main` for the main checkout). See `docs/BUILD.md`.
- The JDK and Android SDK in `E:\Repo\flutter` are shared with another project. Read them,
  never change them.
- Do not run `gradlew --stop` against a shared Gradle home.
- Do not delete existing files on C: without asking.

## Testing

- Test on the emulator. The physical phone is used by another repo.

## Keys

- Signing key and `key.properties`: `E:\Repo\secrets\PaperVault`. Never copy them into
  the repo, print their contents or commit them.

## Git

- Never push or commit to `main`. Without a track, work on `dev-initial`; `main` changes only
  through a pull request, and only when the user asks for one. GitHub enforces this.
- Claude may be credited: a `Co-Authored-By` line in commits and a "Generated with" line in pull requests are allowed (from 2027-01-02). Do not rewrite earlier history.

## Parallel tracks

The work is split in `docs/tracks/`. An agent with a track works on `feat/NN-name` in its own
worktree, may commit and push that branch, and opens a pull request into `dev-initial` without
merging it. `D:\Repo\passwordpdf` and `D:\Repo\Artefact` are read only.

## Design

- The screens were approved on 2027-01-02 (`docs/design/approved/`): build to match them. They
  follow Artefact (`docs/references/ARTEFACT.md`). A change needs the user's approval.
- A screen must hold what the approved Flutter drawing holds (`docs/design/APPROVED-CHECK.md`).
- Copying third-party code or assets: keep its licence notice and add it to `NOTICE` and `CREDITS.md`.
