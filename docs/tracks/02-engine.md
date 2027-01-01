# Track 02: PDF and document engine

| | |
|---|---|
| Branch | `feat/02-engine` |
| Folder | `D:\Repo\PaperVault-02-engine` |
| Builds in | `E:\Repo\PaperVault-build\02-engine` |
| Emulator port | 5604 |
| Wave | 1 |
| Start after | 00 first pull request |
| You may change | `engine` (Rust through UniFFI) |
| Screens | 0 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

Artefact's engine builds for the phone and answers the `PdfEngine` contract.

## Before you start

- `docs/references/ARTEFACT.md`; `D:\Repo\Artefact\engine` and its `NOTICE`.
- Rust: install with `rustup` into the `RUSTUP_HOME` that `env.ps1` sets, then `cargo install cargo-ndk`. The user may have Rust on C:; do not use it.
- NDK 28.2 is in the shared SDK. Artefact itself uses NDK 29 and compileSdk 37: if that is needed, ask, and put an SDK of your own under `E:\Repo\PaperVault-build\common`, never in the shared one.

## Steps

1. Prove first: arm64 and x86_64 build, APK size, render a page, open a password file. Report before going on.
2. Then: encrypt, sign, forms, redact, text extraction, Word, Excel, PowerPoint, with tests on the Flutter app's test files.
3. Record what the engine cannot do (XFA and certificate locking are the doubtful ones) and propose a free library for those.

## Done when

- Other tracks can use `PdfEngine` from a built artifact without installing Rust, or the build says exactly what to install.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|

