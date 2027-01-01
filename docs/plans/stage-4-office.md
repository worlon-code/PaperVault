# Stage 4: Word, Excel, PowerPoint

**Screens:** section H. **Engine:** the Rust document engine.

## Features

- **Word:** view, edit (bold to highlight, alignment, lists, table, divider, page break), find
  and replace, outline, word count, export to PDF. Types: `docx`, `doc`, `odt`, `rtf`, `md`, text.
- **Excel:** view, edit cells and formulas, sheets (add, rename, duplicate, delete), formats,
  borders, rows and columns, sort, find, export a sheet as CSV. Types: `xlsx`, `xls`, `ods`, `csv`.
- **PowerPoint:** view, present full screen, export to PDF.

## Done when

- Saving a file we did not change much keeps the parts we do not understand. Test with real
  files from Word and Excel.
- Unsaved changes are never lost without asking.
