# Track 07: Reader and Quick Preview

| | |
|---|---|
| Branch | `feat/07-reader` |
| Folder | `D:\Repo\PaperVault-07-reader` |
| Builds in | `E:\Repo\PaperVault-build\07-reader` |
| Emulator port | 5614 |
| Wave | 3 |
| Start after | 02 and 04 |
| You may change | `feature-reader` |
| Screens | 29 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

Reading PDFs: viewer, find, pages, read aloud, comments, tabs, Quick Preview.

**Specification:** `docs/design/MOTION.md (Opening files)`

## Before you start

- `PdfEngine` from 02 and `PasswordVault` from 04.
- Artefact: `ui/viewer/`, `preview/`.

## Done when

- Large files open and scroll smoothly on the emulator; Quick Preview works from another app.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| B42 | Open tabs | Artefact tabs |
| B43 | Quick Preview | Artefact QuickPreview |
| B47 | Preview menu | Artefact QuickPreview |
| B48 | Preview, locked file | Artefact QuickPreview |
| B49 | Preview, cannot open | Artefact QuickPreview |
| B50 | Preview, loading | Artefact QuickPreview |
| E01 | PDF viewer | approved library-and-pdf |
| E14 | Viewer with your most used tools | approved password-conflicts-tools |
| E15 | Dark reading | approved library-and-pdf |
| E02 | Viewer menu | viewer_file_actions |
| E03 | Find in document | pdf_viewer_screen |
| E04 | Go to page | PageNavigationDialog |
| E05 | Pages and bookmarks | pdf_navigation_sheet, Artefact |
| E06 | Attachments | pdf_attachments_sheet |
| E07 | Reading mode | Artefact ReadingMode |
| E08 | Read aloud | Artefact ReadAloud |
| E09 | Links and saved place | last_page |
| E10 | Damaged file | pdf_repair_file |
| E11 | File not found | pdf_viewer_screen |
| E12 | Loading | pdf_viewer_screen |
| E13 | XFA form | XfaActivity |
| E17 | Selected text | Artefact ViewerOverlays |
| E18 | Comments | Artefact CommentList |
| E19 | Voice comment | Artefact VoiceSheet |
| E20 | View settings | Artefact ViewerSheets |
| E21 | Hold on a page | Artefact PageMenu |
| E22 | Export highlights | Artefact ViewerSheets |
| E23 | XFA, close without saving | XfaActivity |
| J24 | Opening files | Artefact PreferredApps |
