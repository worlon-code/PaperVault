# Track 10: Word, Excel, PowerPoint

| | |
|---|---|
| Branch | `feat/10-office` |
| Folder | `D:\Repo\PaperVault-10-office` |
| Builds in | `E:\Repo\PaperVault-build\10-office` |
| Emulator port | 5620 |
| Wave | 4 |
| Start after | 02 and 05 |
| You may change | `feature-office` |
| Screens | 21 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

View and edit office files.

**Specification:** `docs/plans/stage-4-office.md`

## Before you start

- `PdfEngine` and the document parts of the engine from 02.

## Done when

- Saving keeps what we did not change, tested with real files; unsaved changes are never lost silently.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| H01 | Word viewer | WordViewerScreen |
| H02 | Word editor | WordEditorScreen, word_ribbon_toolbar |
| H03 | Word menu | word_viewer_screen |
| H04 | Find and replace | word_viewer_screen |
| H05 | Outline and counts | word_viewer_screen |
| H06 | Insert table | word_ribbon_toolbar |
| H07 | Spreadsheet | ExcelViewerScreen, excel_grid_canvas |
| H08 | Cell formatting | excel_ribbon_toolbar |
| H09 | Rows, columns, sort | excel_ribbon_toolbar |
| H10 | Functions | excel_formula_bar |
| H11 | Sheet actions | excel_viewer_screen |
| H12 | Unsaved changes | excel_viewer_screen, word_viewer_screen |
| H13 | Office file error | excel_viewer_screen, office_open_router |
| H14 | Slides viewer | Artefact slides |
| H15 | Present | Artefact PresentMode |
| H16 | Export to PDF | word_to_pdf_service |
| H17 | Text style | word_ribbon_toolbar |
| H18 | Spreadsheet menu | excel_viewer_screen |
| H19 | Selecting cells | excel_grid_canvas |
| H20 | Too big to edit | office_open_router |
| H21 | More for office files | Artefact SheetViewer |
