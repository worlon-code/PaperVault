# Track 05: File manager

| | |
|---|---|
| Branch | `feat/05-files` |
| Folder | `D:\Repo\PaperVault-05-files` |
| Builds in | `E:\Repo\PaperVault-build\05-files` |
| Emulator port | 5610 |
| Wave | 2 |
| Start after | 00 |
| You may change | `feature-files` |
| Screens | 36 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

Our own file manager for the whole phone, and the pickers other tracks use.

**Specification:** `docs/plans/stage-2-library-viewer.md (File manager)`

## Before you start

- Flutter: `features/documents/screens/file_system_browser.dart`; approved drawing `file-manager.png` there.
- You own `FileStore` and the file, folder and destination pickers. Merge the pickers early: tracks 06, 08 and 09 use them.

## Done when

- Copy, move, rename, ZIP and recycle bin have tests on real files; nothing is lost when a copy is cancelled.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| N01 | Storage | new |
| N02 | Folder, grid | file_system_browser |
| N03 | Folder, list | file_system_browser |
| N04 | Recent files | file_system_browser |
| N05 | All documents | file_system_browser |
| N06 | Search in a folder | file_system_browser |
| N07 | Type filter | file_system_browser |
| N08 | Date and size filters | file_system_browser |
| N09 | Sort files | file_system_browser |
| N10 | Folder menu | file_system_browser |
| N11 | Hidden files shown | file_system_browser |
| N12 | Choosing in the file manager | file_system_browser |
| N13 | More for chosen files | new |
| N14 | File options in Files | new, Artefact FileMenu |
| N15 | Folder options | new |
| N16 | New folder | new |
| N17 | Rename | new |
| N18 | Choose where to copy or move | new |
| N19 | Copying | new |
| N20 | Same name while copying | new |
| N21 | Delete from the phone | new |
| N22 | Details | new |
| N23 | A file PaperVault cannot open | AllDocumentsScreen |
| N24 | Inside a ZIP | new |
| N25 | Extract to | new |
| N26 | Choose files to add | FileSystemBrowser |
| N27 | Choose a folder | FileSystemBrowser |
| N28 | Choose one file to merge | FileSystemBrowser, viewer_tools |
| N29 | Allow access to all files | FileSystemBrowser |
| N30 | Empty folder | file_system_browser |
| N31 | Folder Android keeps closed | new |
| N32 | SD card | file_system_browser |
| N33 | Loading a folder | file_system_browser |
| N34 | Moved, with Undo | new |
| N35 | Recycle bin | new |
| N36 | Choose a PDF first | home_screen |
