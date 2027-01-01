# Track 09: Scan and create

| | |
|---|---|
| Branch | `feat/09-scan` |
| Folder | `D:\Repo\PaperVault-09-scan` |
| Builds in | `E:\Repo\PaperVault-build\09-scan` |
| Emulator port | 5618 |
| Wave | 3 |
| Start after | 02 and 05 |
| You may change | `feature-scan` |
| Screens | 13 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

Camera and gallery to PDF: edges, filters, ID card, OCR.

**Specification:** `docs/plans/stage-3-pdf-tools.md (Scan)`

## Before you start

- **Ask the user**: Google's ML Kit scanner is not open source; use CameraX and our own edge finding unless they accept it.
- Flutter: `services/document_edges.dart`, `image_enhancement_service.dart` (uncommitted there: read the working files).

## Done when

- All nine filters, both sides of an ID card, corrected OCR text searchable in the PDF.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| G01 | Scan studio, empty | ImageToPdfStudioScreen |
| G02 | Add a page | studio_views |
| G03 | Pages in the studio | studio_views |
| G04 | Crop and edges | interactive_crop_view, document_edges |
| G05 | Filters and adjust | image_enhancement_service |
| G06 | ID card, front | image_to_pdf_studio_screen |
| G07 | Choose OCR pages | studio_convert |
| G08 | OCR text | studio_ocr_sheet |
| G09 | Page and export settings | studio_convert |
| G10 | PDF created | studio_convert |
| G11 | Discard the scan | image_to_pdf_studio_screen |
| G12 | ID card, back | image_to_pdf_studio_screen |
| G13 | Reorder scanned pages | studio_views |
