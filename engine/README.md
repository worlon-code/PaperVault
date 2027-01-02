# The document engine

PDF and Office work, done by Artefact's Rust engine and called from Kotlin through UniFFI. Other
modules use the `PdfEngine` contract in `core-model`; none of them sees Rust.

| Path | What |
|---|---|
| `src/main/kotlin` | `EngineModule` and the Kotlin behind the contract |
| `mobile/` | the crate built into `libartefact.so`, with the UniFFI interface |
| `crates/`, `vendor/` | the engine and its patched libraries |
| `tool/` | helpers for this build |

## Source

From Artefact (github.com/ArtefactApp/Artefact), commit `811c5516`, folder `engine/`; MIT OR
Apache-2.0 (`LICENSE-MIT`, `LICENSE-APACHE`, `NOTICE-Artefact`). Not copied: the OCR models and
the icons' app code. Changed here:

- the package of the Kotlin bindings (`mobile/uniffi.toml`);
- `mobile/src/lib.rs` reports a lock it cannot open as `UnsupportedLock`.

## What a build needs

Building any module that depends on `engine` compiles Rust. It needs:

- Rust 1.99.0 with `aarch64-linux-android` and `x86_64-linux-android`;
- `cargo-ndk` 4.1.2;
- Android NDK 28.2.13676358.

With rustup, `rust-toolchain.toml` installs the toolchain by itself:

```sh
cargo install cargo-ndk --locked
```

The two cargo tasks are cacheable: with the same engine sources, ABIs and tool versions, Gradle
takes the libraries and bindings from its build cache, and neither runs cargo nor needs Rust.
Release builds always compile.

`-Ppapervault.abis=x86_64` builds one ABI only, which is faster while working.

### On the user's PC

Rust and `cargo-ndk` are already installed under `E:\Repo\PaperVault-build\common`:
`tool\env.ps1` is all a track needs. The first build downloads the crates.

E: is exFAT, which matters twice:

- rustup cannot create its `cargo` and `rustc` links there, so the build calls the toolchain in
  `RUSTUP_HOME` directly;
- cargo cannot unpack crates there ("failed to set mtime"). Unpack them first, once, and again
  whenever `Cargo.lock` changes:

```powershell
D:\Repo\PaperVault-NN-name\engine\tool\unpack-crates.ps1 -LockFile D:\Repo\PaperVault-NN-name\engine\Cargo.lock
```
