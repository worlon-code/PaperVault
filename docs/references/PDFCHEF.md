# PDFChef

`D:\Repo\PDFChef`, commit `bbb313a`. A React and TypeScript web app wrapped for Android and
iPhone with Capacitor. Most tools run in the web view (pdf-lib, PDF.js, jsPDF, Tesseract.js,
qpdf), so that code cannot be used directly in Kotlin. Its Android reader and signature check
are native Java and can be studied or ported.

## Features (38 tools, from its README)

- Edit: view, merge, split, edit text (beta), make fillable, sign, watermark, delete, reorder,
  rotate, extract and crop pages, page numbers, header and footer.
- Convert: create PDF, image to PDF, PDF to image, PDF to Word (beta), Word and PowerPoint to
  PDF (beta), extract text, extract images.
- Optimize: compress, flatten, repair, compare, remove blank pages, batch.
- Secure: verify signatures (apps only), protect, unlock, document info, remove hidden info,
  remove comments, clean up.
- Create: invoice, receipt, quote.

## Useful for us

| Need | What it uses | Where |
|---|---|---|
| PDF writing and encryption | `com.tom-roush:pdfbox-android:2.0.27.0` (Apache-2.0) | `android/app/build.gradle` |
| PDF viewing | `androidx.pdf:pdf-viewer-fragment:1.0.0-beta01` | same |
| Scanning | ML Kit document scanner (Google, not open source) | `scanner/` |
| Reader: search, links, bookmarks | Java | `reader/` |
| Signature verification | Java | `reader/PdfSignatureVerifier.java` |
| Safe file intake | Java | `documents/` |

Java sources are under
`android/app/src/main/java/com/dhananjaytech/zenpdf_allpdftoolsinoneplace/`.
