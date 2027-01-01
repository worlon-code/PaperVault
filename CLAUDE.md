# PaperVault

Native Android (Kotlin) rewrite of the Flutter app in `D:\Repo\passwordpdf`. Read
`docs/PLAN.md` first, then `docs/BACKUP-FORMATS.md` before touching backup code.

## Builds and tools: E: only

- D: holds source code only. No builds, downloads, caches or temporary files on C: or D:.
- Dot-source `tool/env.ps1`, copy the source with `tool/sync.ps1`, and build in
  `E:\Repo\PaperVault-build\src`. See `docs/BUILD.md`.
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

- Never push or commit to `main`. Work on `dev-initial` or another branch; `main` changes only
  through a pull request, and only when the user asks for one. GitHub enforces this.
- No `Co-Authored-By` or other Claude attribution in commits or pull requests.

## Design

- A screen must hold what the approved Flutter drawing holds (`docs/design/APPROVED-CHECK.md`).

- The app gets a new design that follows Artefact (`docs/references/ARTEFACT.md`). Drawings are in
  `docs/design/`; get approval before building them.
- Read `docs/REFERENCES.md` before copying anything from a reference project.
