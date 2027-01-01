# Track 08: PDF tools and signing

| | |
|---|---|
| Branch | `feat/08-tools` |
| Folder | `D:\Repo\PaperVault-08-tools` |
| Builds in | `E:\Repo\PaperVault-build\08-tools` |
| Emulator port | 5616 |
| Wave | 4 |
| Start after | 02, 05 and 07 |
| You may change | `feature-tools` |
| Screens | 54 |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

Every tool, saving a copy to the app library or the phone.

**Specification:** `docs/plans/stage-3-pdf-tools.md`

## Before you start

- Reader entry points from 07, pickers from 05, save sheets from 00.
- The Flutter app's test certificates in `test/fixtures` (copy to E:, do not edit there).

## Done when

- Redaction is proven to remove the text; signatures verify in another tool; warnings appear as the rules say.
- Every screen below matches its approved picture in `docs/design/approved/`, light and dark.
- Tests pass and the EGM review has no open blocker.

## Screens

Open `docs/design/index.html#<id>` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
| F01 | All tools | approved password-conflicts-tools |
| F42 | Make searchable | pdf_searchable, approved library-and-pdf |
| F02 | Tools screen | Artefact ToolsScreen |
| F03 | Edit text and pictures | Artefact Edit |
| F04 | Highlight and note | viewer_tools |
| F05 | Draw on page | PenScreen, Artefact Tools |
| F06 | Sticky note | viewer_tools |
| F07 | Add to page | add_mark_dialog, Artefact FillSign |
| F08 | Place on the page | viewer_placement |
| F09 | Watermark and page numbers | stamp_dialog |
| F10 | Sign with | viewer_tools |
| F11 | Draw or choose a signature | SignaturePadDialog, Artefact FillSign |
| F12 | Signature manager | SignatureManagerScreen |
| F13 | Unlock signatures | SignatureManagerScreen, developer_password_dialog |
| F14 | Rename or delete signature | SignatureManagerScreen |
| F15 | Create my signature | my_signature_screen |
| F16 | My certificate | my_signature_screen |
| F17 | Certificate password | certificate_dialogs |
| F18 | Where to show it | certificate_dialogs, Artefact DigitalSign |
| F19 | Signature check | viewer_certificate, pdf_signature_check |
| F20 | Lock for a person | certificate_unlock, pdf_pubsec |
| F21 | Open a certificate-locked file | certificate_unlock |
| F22 | Fill form fields | PdfFormFillDialog |
| F23 | Tap to fill boxes | viewer_tap_fill, FieldBoxOverlay |
| F24 | Type in a box | _FieldTextDialog |
| F25 | Merge warning | viewer_tools |
| F26 | Redact | viewer_redact |
| F27 | Split PDF | SplitPdfDialog, Artefact |
| F28 | Organise pages | PagesScreen |
| F29 | Combine files | pdf_tools_service |
| F30 | Crop pages | Artefact crop |
| F31 | Compress | viewer_export, pdf_compress |
| F32 | Export | viewer_export, Artefact |
| F33 | Protect with password | pdf_lock, pdf_password_service |
| F34 | Remove password | pdf_password_service |
| F36 | Remove annotations | markup_sheets, _Picker |
| F37 | Working on a file | viewer_file_actions |
| F39 | Print | pdf_print |
| F40 | Mark up menu | markup_sheets |
| F41 | Warning before a change | pdf_viewer_screen, tool_rules |
| F43 | Before redacting | viewer_redact |
| F44 | Import a certificate | my_signature_screen |
| F45 | Delete my certificate | my_signature_screen |
| F46 | Copies lose protection | pdf_viewer_screen, viewer_export |
| F47 | Discard typed boxes | viewer_tap_fill |
| F48 | Compress could not help | viewer_export |
| F49 | Signature details | certificate_dialogs, Artefact |
| F50 | Signature name taken | signature_pad_dialog |
| F51 | Tools this file cannot use | tool_rules |
| F52 | Insert pages | Artefact PagesScreen |
| F53 | Add a link | Artefact Edit |
| F54 | Measure | Artefact QuickTools |
| F55 | Text to PDF | Artefact |
| J26 | Signatures | approved settings |
