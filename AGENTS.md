# Instructions for any agent

Read [CLAUDE.md](CLAUDE.md): its rules apply to every agent, not only Claude. If you were
given a track, read [docs/tracks/README.md](docs/tracks/README.md) and your track's file.

**Language (decided 2027-01-02):** the app is Kotlin; the PDF and document engine is Rust
(Artefact's), called through UniFFI. Only track 02 writes Rust. Every other track writes Kotlin
and reaches the engine through the contracts in `core-model`, never directly. Do not add another
PDF library without the user's approval.

On the user's PC, builds, tools and temporary files go on E: only. A cloud agent sets up its own
machine.

**Anything for later must be a GitHub issue.** This covers future features, bugs you find and do
not fix now, and checks that were not done. A note in a pull request, a document or a chat is
not enough. When the user moves a feature, a screen or a fix to
later, open an issue in `worlon-code/PaperVault` with the `enhancement` or `bug` label, or extend
one that already covers it. Write it so that a new agent can start from it alone: why it waits,
the screens and files involved, the options, what must be settled and what counts as done. The
repo is public, so put nothing private in it. Then mark the screens `Parked` in
`docs/design/screens.js`, run `node tool/make_tracks.js`, and do not build them.

**Close an issue when it is fixed.** Close it once the fix is merged into `dev-initial` and tested, with a
comment naming the pull request and how it was checked: `gh issue close N --comment "..."`. Pull
requests into `dev-initial` do not close issues by themselves (GitHub does that only on `main`), so
name the issue in the pull request and close it after the merge. If only part is fixed, say which part
in a comment and leave it open.

Label an issue `track-NN` for each track it concerns. Before you start a track, read the open issues
with its label: `gh issue list --label track-NN`.

Parked now: locking a PDF for a certificate (F20):
[issue 5](https://github.com/worlon-code/PaperVault/issues/5); local AI (L01 to L11):
[issue 6](https://github.com/worlon-code/PaperVault/issues/6).

Use the EGM plugin to review your design before coding and your work before a pull request.
If it is not installed, the README there says how to install it.
