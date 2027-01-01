# Instructions for any agent

Read [CLAUDE.md](CLAUDE.md): its rules apply to every agent, not only Claude. If you were
given a track, read [docs/tracks/README.md](docs/tracks/README.md) and your track's file.

**Language (decided 2027-01-02):** the app is Kotlin; the PDF and document engine is Rust
(Artefact's), called through UniFFI. Only track 02 writes Rust. Every other track writes Kotlin
and reaches the engine through the contracts in `core-model`, never directly. Do not add another
PDF library without the user's approval.

On the user's PC, builds, tools and temporary files go on E: only. A cloud agent sets up its own
machine.

Use the EGM plugin to review your design before coding and your work before a pull request.
If it is not installed, the README there says how to install it.
