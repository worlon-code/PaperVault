# Stage 3: PDF tools, signing, scanning

**Screens:** section F, G, B40, E06, E10, E13.

## Features

- **Edit:** text and pictures, highlight, underline, strike, notes, pen, ruler, text, date, tick
  and cross marks, watermark, page numbers, remove annotations.
- **Pages:** organise, turn, delete, insert, extract, crop, split, combine.
- **Forms:** fill, tap-to-fill boxes, flatten, XFA.
- **Sign:** drawn signatures and manager, own certificate (create, import, back up), sign with
  a `.p12`, visible or hidden, check signatures.
- **Protect:** password on and off, open certificate-locked files, redact. Locking for a certificate (F20) is a later feature: issue 5.
- **Convert and fix:** compress (also to a target size), export pages as images or text, PDF to
  Word, repair, print, attachments.
- **Scan:** camera, gallery, edges and crop, filters, ID card, OCR, page settings, searchable PDF.

## Order

1. Write a test for each thing the Flutter app does today, using its test files.
2. Try it on the Rust engine. Record what it cannot do (XFA and certificate locking need
   checking first) and choose a free library for those.
3. Build tools in this order: pages, marks, forms, protect, sign, redact, compress, edit text,
   scan.

## Rules

- A tool saves a copy; the original stays unless the user says to overwrite.
- Redaction must remove the content, and a test must prove the text is gone.
- The scanner: Google's ML Kit scanner is not open source. Use CameraX with our own edge
  finding, or ask the user to accept ML Kit.
- OCR: the engine's models are CC-BY-SA-4.0; list them in the licences screen.
