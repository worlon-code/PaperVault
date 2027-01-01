# Track 06: Home, library, opening files, notifications

| | |
|---|---|
| Branch | `feat/06-library` |
| Folder | `D:\Repo\PaperVault-06-library` |
| Builds in | `E:\Repo\PaperVault-build\06-library` |
| Emulator port | 5612 |
| Wave | 2 |
| Start after | 00; 05 for pickers |
| You may change | `feature-library` |
| Screens | 63 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

Home, My Library, On Phone, file options, incoming files, shortcuts and job notifications.

**Specification:** `docs/plans/stage-2-library-viewer.md and behaviour-rules.md (Files, Incoming files)`

## Before you start

- You own `LibraryStore`.
- Approved drawing `library-and-pdf.png` and `password-conflicts-tools.png` in the Flutter repo.

## Done when

- A restored library opens its files; name clashes never overwrite without asking.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| B01 | Home | approved home-and-lock |
| B52 | Home, nothing yet | approved home-and-lock |
| B02 | Create menu | Artefact CreateDock |
| B03 | Main navigation | approved home-and-lock |
| B04 | Library, grid | approved library-and-pdf |
| B05 | Library, list | approved library-and-pdf |
| B06 | Empty library | dashboard_list |
| B07 | Inside a folder | dashboard_list |
| B08 | Synced folder menu | dashboard_list |
| B09 | File options | Artefact FileMenu |
| B10 | Choosing in the library | approved library-and-pdf |
| B45 | More for several files | dashboard_actions |
| B11 | On Phone | approved library-and-pdf |
| B53 | Choosing on the phone | approved library-and-pdf |
| B12 | Files menu | Artefact FilesScreen |
| B14 | File options on the phone | Artefact FileMenu, AllDocumentsScreen |
| B46 | Open with another app | Android chooser |
| B51 | Share | Android share sheet |
| B15 | Recent | RecentDocumentsScreen |
| B16 | Clear history | RecentDocumentsScreen |
| B17 | Search | approved library-and-pdf |
| B18 | Sort by | approved password-conflicts-tools |
| B19 | Filter menu | filter_menu |
| B20 | Move to folder | folder_selection_dialog |
| B21 | New folder | FolderSelectionDialog |
| B22 | Rename file | dashboard_actions |
| B23 | Files already added | DuplicateFilesDialog |
| B24 | Several names already taken | approved password-conflicts-tools |
| B25 | Cancel the move | ConflictResolutionDialog |
| B26 | File already exists | sheets |
| B54 | Rename to move | approved password-conflicts-tools |
| B27 | Folder already exists | dashboard_import |
| B28 | Import the Download folder | dashboard_import |
| B29 | Importing | dashboard_import |
| B30 | Delete synced folder | dashboard_list |
| B31 | Delete items | approved password-conflicts-tools |
| B32 | Delete for good, locked | DeleteConfirmationDialog |
| B33 | Removed files | RemovedFilesScreen |
| B34 | Recently deleted | Artefact RecentlyDeleted |
| B35 | File information | approved file-information |
| B55 | Protected file with copies | approved file-information |
| B56 | Missing file | approved file-information |
| B36 | Copies | approved file-information |
| B37 | Same name in many places | main |
| B38 | Export as ZIP | dashboard_export |
| B39 | Export progress | ExportProgressScreen |
| B40 | Compress several | dashboard_export, batch_compress |
| B41 | File shared to the app | incoming_file |
| B44 | Launcher shortcuts | launch_shortcuts |
| B57 | Cannot open a shared file | IncomingFiles |
| B58 | Library menu | document_dashboard_screen |
| B59 | Job running, library header | document_dashboard_screen |
| B60 | Library could not be read | main, document_service |
| B61 | Rename folder | dashboard_list |
| B62 | Delete folders | dashboard_actions |
| B63 | Delete permanently, first warning | DeleteConfirmationDialog |
| B64 | Job results | batch_compress, export_queue_service |
| B65 | Already imported folder | dashboard_import |
| B66 | Import a folder | dashboard_import |
| B67 | Clear removed files | RemovedFilesScreen |
| B68 | Already in your library | main |
| B69 | On Phone, by folder | all_documents_screen |
| M08 | Notifications | export_queue_service, main |
