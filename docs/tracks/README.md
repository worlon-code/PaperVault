# Building PaperVault in parallel

The app is split into 12 tracks. One agent takes one track. The screens are approved
(2027-01-02); their pictures are in `../design/approved/`.

## Kotlin and Rust

Decided: Kotlin for the app, Artefact's Rust engine for PDF and office work. Track 02 owns the
engine and the engine contracts (`core-model/.../engine/`). Other tracks code against those
contracts and do not need Rust. Anything the engine cannot do, track 02 reports to the user
before a library is added.

## Order

| Wave | Tracks, at the same time | Starts when |
|---|---|---|
| 0 | 00 foundation | now, alone |
| 1 | 01 backup, 02 engine, 03 lock and settings | 00's first pull request is merged |
| 2 | 04 passwords, 05 files, 06 library | 00 is merged |
| 3 | 07 reader, 09 scan, 11 extras | what each waits for is merged |
| 4 | 08 tools, 10 office | 07, 05 and 02 are merged |

At most **three agents at once** on this PC: it has 16 GB of memory, and a build with an
emulator takes much of it.

## On this PC or in the cloud

**On this PC: use E: for everything but source.** Builds, Gradle, Rust, emulators, downloads and
temporary files go under `E:\Repo\PaperVault-build`, through `tool/env.ps1`. Nothing on C:
or D:. This is not optional.

**In the cloud:** set up the machine as you like. The E: paths and `tool/*.ps1` do not apply.
You need JDK 17, Android SDK 36 and an NDK (Rust for the engine). The reference code comes from
`github.com/ArtefactApp/Artefact`; the old app
`worlon-code/passwordpdf` is private, so ask the user for access if your track needs it. Without
an emulator, say which screens you could not compare, and do not claim them done. Branches,
rules, EGM and pull requests are the same.

The table below is for this PC.

## What you need before starting

| Thing | Check | Notes |
|---|---|---|
| Git and GitHub CLI, signed in | `gh auth status` | If signed out, ask the user to run `gh auth login` |
| Node | `node --version` | For the screen viewer |
| JDK 17, Android SDK 36, NDK 28.2 | set by `tool/env.ps1` | Shared with another project: read only |
| Emulator | `tool/emu.ps1` | Your own, on your track's port. Never the physical phone |
| EGM plugin | below | Required |
| Read access | | `D:\Repo\passwordpdf` (the old app), `D:\Repo\Artefact` |

Track 02 also installs Rust. No track needs the release signing key.

## Install EGM

EGM reviews designs with fresh reviewers. Check first (`claude plugin list` or
`codex plugin list`); if it is missing:

Claude Code:

```powershell
claude plugin marketplace add google/elephant-goldfish-model
```

```powershell
claude plugin install egm@egm
```

Codex CLI:

```powershell
codex plugin marketplace add google/elephant-goldfish-model
```

```powershell
codex plugin add egm@egm
```

Codex desktop and ChatGPT install from the
[EGM plugin page](https://chatgpt.com/plugins/plugins_6aeb90f47ec88191a3c107e01d3eb357).
Antigravity CLI: `agy plugin install https://github.com/google/elephant-goldfish-model`.
**Start a new session after installing.** Install the whole plugin, not only its skills. Other
hosts: the project's `docs/harnesses.md`. A host that cannot start fresh subagents cannot run
the review: say so instead of skipping it.

## Set up your track

On this PC (in the cloud, clone the repo and branch from `origin/dev-initial`). Replace `NN-name` with your track's.

```powershell
git -C D:\Repo\PaperVault fetch origin
```

```powershell
git -C D:\Repo\PaperVault worktree add D:\Repo\PaperVault-NN-name -b feat/NN-name origin/dev-initial
```

```powershell
. D:\Repo\PaperVault-NN-name\tool\env.ps1
```

```powershell
D:\Repo\PaperVault-NN-name\tool\sync.ps1
```

Build in `E:\Repo\PaperVault-build\NN-name\src`, never on D:. Start your emulator with
`tool\emu.ps1` and build x86_64 for it.

## How to work

1. **Design.** Write `docs/tracks/design/NN-name.md`: what you will build, its modules, the
   contracts you use and provide, data, tests, and the order. `egm-draft` helps.
2. **Review it before coding.** Claude Code: `/egm:egm-review docs/tracks/design/NN-name.md`.
   Codex: pick the EGM review skill, or ask for `/egm` on that file. Fix what is real.
3. **Build** in small commits, tests first for anything that reads or changes a file.
4. **Compare** each screen with its approved picture on the emulator, light and dark. Use
   `egm` fresh reviewers for the comparison.
5. **Review the result** with EGM: the code against your design, the screens and
   `docs/plans/behaviour-rules.md`.
6. **CI** must pass (`.github/workflows/ci.yml`). Releases: `../RELEASE.md`.
7. **Pull request** into `dev-initial`: what is done, what is not, how you tested it. Do not
   merge it.

## Merging

Tracks merge into `dev-initial` through pull requests. `main` changes only when the user asks.

## Rules

- Change only your modules and your own `docs/tracks/design/` file. A change to `core-*`,
  `app`, the version catalog or `settings.gradle` is a separate small pull request titled
  `core: ...`, merged before you depend on it.
- Each morning and before a pull request: `git fetch`, then rebase on `origin/dev-initial`.
- Never push or commit to `main` or `dev-initial` directly. Never force-push a shared branch.
- Agents may credit themselves in commits and pull requests (allowed from 2027-01-02).
- The repo is public: no keys, tokens, passwords or hashes, and only made-up test data.
- The old app's repo and the reference repos are read only. Copy what you need to E:.
- Before any command that edits many files, name the folder with an absolute path or
  `git -C`, and check it. A `cd` that failed once damaged the old app's repo.
- Delete only inside your own worktree and build folder.
- Copying third-party code: keep the licence notice and add it to `NOTICE` and `CREDITS.md`.
- A screen you think should differ from its picture: ask the user first.
- Parked screens (L01 to L11, local AI) are not built.
