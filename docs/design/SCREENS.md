# Screen list

Made from `screens.js`. "From" is the Flutter screen, approved drawing or project it comes from.

## Opening and lock

| Id | Screen | Stage | From |
|---|---|---|---|
| A01 | Opening | Stage 2 | animated_splash_logo |
| A02 | Welcome | Stage 2 | Artefact onboarding |
| A03 | Bring your data | Stage 1 | new |
| A04 | Allow file access | Stage 2 | permission_service |
| A05 | What's new | Stage 2 | WhatsNewDialog |
| A06 | Fingerprint lock | Stage 2 | BiometricLockScreen |
| A07 | Enter PIN | Stage 2 | PinEntryScreen, approved home-and-lock |
| A08 | Set a PIN | Stage 2 | PinPage |
| A12 | Wrong PIN | Stage 2 | approved home-and-lock |
| A13 | Confirm PIN | Stage 2 | approved home-and-lock |
| A09 | Security question | Stage 2 | security_question_service |
| A10 | Leave the app | Stage 2 | main |
| A14 | Choose a question | Stage 2 | security_question_service |
| A15 | Too many wrong PINs | Stage 2 | proposed, pin_entry_screen |
| A16 | Allow notifications | Stage 2 | permission_service |

## Home, library and files

| Id | Screen | Stage | From |
|---|---|---|---|
| B01 | Home | Stage 2 | approved home-and-lock |
| B52 | Home, nothing yet | Stage 2 | approved home-and-lock |
| B02 | Create menu | Stage 2 | Artefact CreateDock |
| B03 | Main navigation | Stage 2 | approved home-and-lock |
| B04 | Library, grid | Stage 2 | approved library-and-pdf |
| B05 | Library, list | Stage 2 | approved library-and-pdf |
| B06 | Empty library | Stage 2 | dashboard_list |
| B07 | Inside a folder | Stage 2 | dashboard_list |
| B08 | Synced folder menu | Stage 2 | dashboard_list |
| B09 | File options | Stage 2 | Artefact FileMenu |
| B10 | Choosing in the library | Stage 2 | approved library-and-pdf |
| B45 | More for several files | Stage 2 | dashboard_actions |
| B11 | On Phone | Stage 2 | approved library-and-pdf |
| B53 | Choosing on the phone | Stage 2 | approved library-and-pdf |
| B12 | Files menu | Stage 2 | Artefact FilesScreen |
| B14 | File options on the phone | Stage 2 | Artefact FileMenu, AllDocumentsScreen |
| B46 | Open with another app | Stage 2 | Android chooser |
| B51 | Share | Stage 2 | Android share sheet |
| B15 | Recent | Stage 2 | RecentDocumentsScreen |
| B16 | Clear history | Stage 2 | RecentDocumentsScreen |
| B17 | Search | Stage 2 | approved library-and-pdf |
| B18 | Sort by | Stage 2 | approved password-conflicts-tools |
| B19 | Filter menu | Stage 2 | filter_menu |
| B20 | Move to folder | Stage 2 | folder_selection_dialog |
| B21 | New folder | Stage 2 | FolderSelectionDialog |
| B22 | Rename file | Stage 2 | dashboard_actions |
| B23 | Files already added | Stage 2 | DuplicateFilesDialog |
| B24 | Several names already taken | Stage 2 | approved password-conflicts-tools |
| B25 | Cancel the move | Stage 2 | ConflictResolutionDialog |
| B26 | File already exists | Stage 2 | sheets |
| B54 | Rename to move | Stage 2 | approved password-conflicts-tools |
| B27 | Folder already exists | Stage 2 | dashboard_import |
| B28 | Import the Download folder | Stage 2 | dashboard_import |
| B29 | Importing | Stage 2 | dashboard_import |
| B30 | Delete synced folder | Stage 2 | dashboard_list |
| B31 | Delete items | Stage 2 | approved password-conflicts-tools |
| B32 | Delete for good, locked | Stage 2 | DeleteConfirmationDialog |
| B33 | Removed files | Stage 2 | RemovedFilesScreen |
| B34 | Recently deleted | Stage 2 | Artefact RecentlyDeleted |
| B35 | File information | Stage 2 | approved file-information |
| B55 | Protected file with copies | Stage 2 | approved file-information |
| B56 | Missing file | Stage 2 | approved file-information |
| B36 | Copies | Stage 2 | approved file-information |
| B37 | Same name in many places | Stage 2 | main |
| B38 | Export as ZIP | Stage 2 | dashboard_export |
| B39 | Export progress | Stage 2 | ExportProgressScreen |
| B40 | Compress several | Stage 3 | dashboard_export, batch_compress |
| B41 | File shared to the app | Stage 2 | incoming_file |
| B42 | Open tabs | Stage 2 | Artefact tabs |
| B43 | Quick Preview | Stage 2 | Artefact QuickPreview |
| B47 | Preview menu | Stage 2 | Artefact QuickPreview |
| B48 | Preview, locked file | Stage 2 | Artefact QuickPreview |
| B49 | Preview, cannot open | Stage 2 | Artefact QuickPreview |
| B50 | Preview, loading | Stage 2 | Artefact QuickPreview |
| B44 | Launcher shortcuts | Stage 2 | launch_shortcuts |
| B57 | Cannot open a shared file | Stage 2 | IncomingFiles |
| B58 | Library menu | Stage 2 | document_dashboard_screen |
| B59 | Job running, library header | Stage 2 | document_dashboard_screen |
| B60 | Library could not be read | Stage 2 | main, document_service |
| B61 | Rename folder | Stage 2 | dashboard_list |
| B62 | Delete folders | Stage 2 | dashboard_actions |
| B63 | Delete permanently, first warning | Stage 2 | DeleteConfirmationDialog |
| B64 | Job results | Stage 2 | batch_compress, export_queue_service |
| B65 | Already imported folder | Stage 2 | dashboard_import |
| B66 | Import a folder | Stage 2 | dashboard_import |
| B67 | Clear removed files | Stage 2 | RemovedFilesScreen |
| B68 | Already in your library | Stage 2 | main |
| B69 | On Phone, by folder | Stage 2 | all_documents_screen |

## File manager

| Id | Screen | Stage | From |
|---|---|---|---|
| N01 | Storage | Stage 2 | new |
| N02 | Folder, grid | Stage 2 | file_system_browser |
| N03 | Folder, list | Stage 2 | file_system_browser |
| N04 | Recent files | Stage 2 | file_system_browser |
| N05 | All documents | Stage 2 | file_system_browser |
| N06 | Search in a folder | Stage 2 | file_system_browser |
| N07 | Type filter | Stage 2 | file_system_browser |
| N08 | Date and size filters | Stage 2 | file_system_browser |
| N09 | Sort files | Stage 2 | file_system_browser |
| N10 | Folder menu | Stage 2 | file_system_browser |
| N11 | Hidden files shown | Stage 2 | file_system_browser |
| N12 | Choosing in the file manager | Stage 2 | file_system_browser |
| N13 | More for chosen files | Stage 2 | new |
| N14 | File options in Files | Stage 2 | new, Artefact FileMenu |
| N15 | Folder options | Stage 2 | new |
| N16 | New folder | Stage 2 | new |
| N17 | Rename | Stage 2 | new |
| N18 | Choose where to copy or move | Stage 2 | new |
| N19 | Copying | Stage 2 | new |
| N20 | Same name while copying | Stage 2 | new |
| N21 | Delete from the phone | Stage 2 | new |
| N22 | Details | Stage 2 | new |
| N23 | A file PaperVault cannot open | Stage 2 | AllDocumentsScreen |
| N24 | Inside a ZIP | Stage 2 | new |
| N25 | Extract to | Stage 2 | new |
| N26 | Choose files to add | Stage 2 | FileSystemBrowser |
| N27 | Choose a folder | Stage 2 | FileSystemBrowser |
| N28 | Choose one file to merge | Stage 2 | FileSystemBrowser, viewer_tools |
| N29 | Allow access to all files | Stage 2 | FileSystemBrowser |
| N30 | Empty folder | Stage 2 | file_system_browser |
| N31 | Folder Android keeps closed | Stage 2 | new |
| N32 | SD card | Stage 2 | file_system_browser |
| N33 | Loading a folder | Stage 2 | file_system_browser |
| N34 | Moved, with Undo | Stage 2 | new |
| N35 | Recycle bin | Stage 2 | new |
| N36 | Choose a PDF first | Stage 2 | home_screen |

## Passwords

| Id | Screen | Stage | From |
|---|---|---|---|
| C01 | Password list | Stage 2 | PasswordManagerScreen |
| C02 | No passwords yet | Stage 2 | PasswordManagerScreen |
| C03 | Add password | Stage 2 | AddPasswordDialog |
| C04 | Name already used | Stage 2 | AddPasswordDialog |
| C05 | Password details | Stage 2 | PasswordManagerScreen |
| C06 | Password menu | Stage 2 | PasswordManagerScreen |
| C07 | Rename password | Stage 2 | PasswordManagerScreen |
| C08 | Delete password | Stage 2 | PasswordManagerScreen |
| C09 | Restore an old password | Stage 2 | PasswordManagerScreen |
| C10 | Set up encryption key | Stage 2 | _EncryptionKeySetupDialog |
| C11 | Saved passwords for a locked file | Stage 2 | approved password-conflicts-tools |
| C12 | Enter a new password | Stage 2 | PasswordSelectionDialog |
| C13 | Already saved | Stage 2 | PasswordSelectionDialog |
| C14 | Password backup menu | Stage 2 | PasswordManagerScreen |
| C15 | Confirm it is you | Stage 2 | PasswordManagerScreen |
| C16 | Answer your question | Stage 2 | security_question_service |
| C17 | Passwords cannot be read | Stage 2 | encryption_service, cloud_backup_screen |
| C18 | Same password already saved | Stage 2 | AddPasswordDialog |

## Backup and restore

| Id | Screen | Stage | From |
|---|---|---|---|
| D01 | Backup and restore | Stage 1 | approved settings |
| D02 | Set a passphrase | Stage 1 | _PassphraseDialog |
| D03 | Backup ready | Stage 1 | password_manager_screen, settings_screen |
| D04 | Pick a backup file | Stage 1 | password_restore, settings_screen |
| D05 | Enter passphrase | Stage 1 | _PassphraseDialog |
| D06 | Wrong passphrase or damaged | Stage 1 | password_restore |
| D07 | Review passwords | Stage 1 | restore_conflict_table |
| D08 | Rename on import | Stage 1 | restore_conflict_table |
| D09 | Review documents | Stage 1 | approved settings, LibraryReviewScreen |
| D10 | Replace the library | Stage 1 | LibraryReviewScreen |
| D11 | Restore done, undo | Stage 1 | LibraryReviewScreen |
| D12 | Drive, not connected | Stage 1 | cloud_backup_views |
| D13 | Drive, connected | Stage 1 | cloud_backup_views |
| D14 | Signatures to include | Stage 1 | CloudBackupScreen |
| D15 | Working | Stage 1 | cloud_backup_service |
| D16 | What to restore | Stage 1 | CloudBackupScreen |
| D17 | Restore summary | Stage 1 | restoreEach |
| D18 | Delete Drive backups | Stage 1 | cloud_backup_screen |
| D19 | No connection | Stage 1 | drive_client |
| D20 | Choose what to restore | Stage 1 | library_review_screen |
| D21 | Confirm before Drive | Stage 1 | cloud_backup_screen |
| D22 | Drive passphrase | Stage 1 | cloud_backup_screen |
| D23 | Sign out of Google access | Stage 1 | cloud_backup_views |

## Reader

| Id | Screen | Stage | From |
|---|---|---|---|
| E01 | PDF viewer | Stage 2 | approved library-and-pdf |
| E14 | Viewer with your most used tools | Stage 2 | approved password-conflicts-tools |
| E15 | Dark reading | Stage 2 | approved library-and-pdf |
| E16 | No saved password opens it | Stage 2 | approved library-and-pdf |
| E02 | Viewer menu | Stage 2 | viewer_file_actions |
| E03 | Find in document | Stage 2 | pdf_viewer_screen |
| E04 | Go to page | Stage 2 | PageNavigationDialog |
| E05 | Pages and bookmarks | Stage 2 | pdf_navigation_sheet, Artefact |
| E06 | Attachments | Stage 3 | pdf_attachments_sheet |
| E07 | Reading mode | Stage 2 | Artefact ReadingMode |
| E08 | Read aloud | Stage 2 | Artefact ReadAloud |
| E09 | Links and saved place | Stage 2 | last_page |
| E10 | Damaged file | Stage 3 | pdf_repair_file |
| E11 | File not found | Stage 2 | pdf_viewer_screen |
| E12 | Loading | Stage 2 | pdf_viewer_screen |
| E13 | XFA form | Stage 3 | XfaActivity |
| E17 | Selected text | Stage 2 | Artefact ViewerOverlays |
| E18 | Comments | Stage 3 | Artefact CommentList |
| E19 | Voice comment | Stage 3 | Artefact VoiceSheet |
| E20 | View settings | Stage 2 | Artefact ViewerSheets |
| E21 | Hold on a page | Stage 3 | Artefact PageMenu |
| E22 | Export highlights | Stage 3 | Artefact ViewerSheets |
| E23 | XFA, close without saving | Stage 3 | XfaActivity |
| E24 | Unlocking by itself | Stage 2 | pdf_viewer_screen, password_candidates |
| E25 | Opened with a saved password | Stage 2 | pdf_viewer_screen |
| E26 | Wrong password | Stage 2 | password_selection_dialog |

## PDF tools and signing

| Id | Screen | Stage | From |
|---|---|---|---|
| F01 | All tools | Stage 3 | approved password-conflicts-tools |
| F42 | Make searchable | Stage 3 | pdf_searchable, approved library-and-pdf |
| F02 | Tools screen | Stage 3 | Artefact ToolsScreen |
| F03 | Edit text and pictures | Stage 3 | Artefact Edit |
| F04 | Highlight and note | Stage 3 | viewer_tools |
| F05 | Draw on page | Stage 3 | PenScreen, Artefact Tools |
| F06 | Sticky note | Stage 3 | viewer_tools |
| F07 | Add to page | Stage 3 | add_mark_dialog, Artefact FillSign |
| F08 | Place on the page | Stage 3 | viewer_placement |
| F09 | Watermark and page numbers | Stage 3 | stamp_dialog |
| F10 | Sign with | Stage 3 | viewer_tools |
| F11 | Draw or choose a signature | Stage 3 | SignaturePadDialog, Artefact FillSign |
| F12 | Signature manager | Stage 3 | SignatureManagerScreen |
| F13 | Unlock signatures | Stage 3 | SignatureManagerScreen, developer_password_dialog |
| F14 | Rename or delete signature | Stage 3 | SignatureManagerScreen |
| F15 | Create my signature | Stage 3 | my_signature_screen |
| F16 | My certificate | Stage 3 | my_signature_screen |
| F17 | Certificate password | Stage 3 | certificate_dialogs |
| F18 | Where to show it | Stage 3 | certificate_dialogs, Artefact DigitalSign |
| F19 | Signature check | Stage 3 | viewer_certificate, pdf_signature_check |
| F20 | Lock for a person | Stage 3 | certificate_unlock, pdf_pubsec |
| F21 | Open a certificate-locked file | Stage 3 | certificate_unlock |
| F22 | Fill form fields | Stage 3 | PdfFormFillDialog |
| F23 | Tap to fill boxes | Stage 3 | viewer_tap_fill, FieldBoxOverlay |
| F24 | Type in a box | Stage 3 | _FieldTextDialog |
| F25 | Merge warning | Stage 3 | viewer_tools |
| F26 | Redact | Stage 3 | viewer_redact |
| F27 | Split PDF | Stage 3 | SplitPdfDialog, Artefact |
| F28 | Organise pages | Stage 3 | PagesScreen |
| F29 | Combine files | Stage 3 | pdf_tools_service |
| F30 | Crop pages | Stage 3 | Artefact crop |
| F31 | Compress | Stage 3 | viewer_export, pdf_compress |
| F32 | Export | Stage 3 | viewer_export, Artefact |
| F33 | Protect with password | Stage 3 | pdf_lock, pdf_password_service |
| F34 | Remove password | Stage 3 | pdf_password_service |
| F35 | Save a copy | Stage 3 | viewer_file_actions |
| F36 | Remove annotations | Stage 3 | markup_sheets, _Picker |
| F37 | Working on a file | Stage 3 | viewer_file_actions |
| F38 | Saved | Stage 3 | viewer_file_actions |
| F39 | Print | Stage 3 | pdf_print |
| F40 | Mark up menu | Stage 3 | markup_sheets |
| F41 | Warning before a change | Stage 3 | pdf_viewer_screen, tool_rules |
| F43 | Before redacting | Stage 3 | viewer_redact |
| F44 | Import a certificate | Stage 3 | my_signature_screen |
| F45 | Delete my certificate | Stage 3 | my_signature_screen |
| F46 | Copies lose protection | Stage 3 | pdf_viewer_screen, viewer_export |
| F47 | Discard typed boxes | Stage 3 | viewer_tap_fill |
| F48 | Compress could not help | Stage 3 | viewer_export |
| F49 | Signature details | Stage 3 | certificate_dialogs, Artefact |
| F50 | Signature name taken | Stage 3 | signature_pad_dialog |
| F51 | Tools this file cannot use | Stage 3 | tool_rules |
| F52 | Insert pages | Stage 3 | Artefact PagesScreen |
| F53 | Add a link | Stage 3 | Artefact Edit |
| F54 | Measure | Stage 3 | Artefact QuickTools |
| F55 | Text to PDF | Stage 3 | Artefact |
| F56 | Save to app library | Stage 3 | viewer_file_actions |
| F57 | Save to phone | Stage 3 | viewer_file_actions |

## Scan and create

| Id | Screen | Stage | From |
|---|---|---|---|
| G01 | Scan studio, empty | Stage 3 | ImageToPdfStudioScreen |
| G02 | Add a page | Stage 3 | studio_views |
| G03 | Pages in the studio | Stage 3 | studio_views |
| G04 | Crop and edges | Stage 3 | interactive_crop_view, document_edges |
| G05 | Filters and adjust | Stage 3 | image_enhancement_service |
| G06 | ID card, front | Stage 3 | image_to_pdf_studio_screen |
| G07 | Choose OCR pages | Stage 3 | studio_convert |
| G08 | OCR text | Stage 3 | studio_ocr_sheet |
| G09 | Page and export settings | Stage 3 | studio_convert |
| G10 | PDF created | Stage 3 | studio_convert |
| G11 | Discard the scan | Stage 3 | image_to_pdf_studio_screen |
| G12 | ID card, back | Stage 3 | image_to_pdf_studio_screen |
| G13 | Reorder scanned pages | Stage 3 | studio_views |

## Word, Excel and PowerPoint

| Id | Screen | Stage | From |
|---|---|---|---|
| H01 | Word viewer | Stage 4 | WordViewerScreen |
| H02 | Word editor | Stage 4 | WordEditorScreen, word_ribbon_toolbar |
| H03 | Word menu | Stage 4 | word_viewer_screen |
| H04 | Find and replace | Stage 4 | word_viewer_screen |
| H05 | Outline and counts | Stage 4 | word_viewer_screen |
| H06 | Insert table | Stage 4 | word_ribbon_toolbar |
| H07 | Spreadsheet | Stage 4 | ExcelViewerScreen, excel_grid_canvas |
| H08 | Cell formatting | Stage 4 | excel_ribbon_toolbar |
| H09 | Rows, columns, sort | Stage 4 | excel_ribbon_toolbar |
| H10 | Functions | Stage 4 | excel_formula_bar |
| H11 | Sheet actions | Stage 4 | excel_viewer_screen |
| H12 | Unsaved changes | Stage 4 | excel_viewer_screen, word_viewer_screen |
| H13 | Office file error | Stage 4 | excel_viewer_screen, office_open_router |
| H14 | Slides viewer | Stage 4 | Artefact slides |
| H15 | Present | Stage 4 | Artefact PresentMode |
| H16 | Export to PDF | Stage 4 | word_to_pdf_service |
| H17 | Text style | Stage 4 | word_ribbon_toolbar |
| H18 | Spreadsheet menu | Stage 4 | excel_viewer_screen |
| H19 | Selecting cells | Stage 4 | excel_grid_canvas |
| H20 | Too big to edit | Stage 4 | office_open_router |
| H21 | More for office files | Stage 4 | Artefact SheetViewer |

## Notes, voice, photos, QR and widgets

| Id | Screen | Stage | From |
|---|---|---|---|
| I01 | Notes and lists | Stage 5 | Artefact notes |
| I02 | Note editor | Stage 5 | Artefact NoteEditor |
| I03 | To-do and shopping list | Stage 5 | Artefact todo |
| I04 | Quick to-do tile | Stage 5 | Artefact QuickTodo |
| I05 | Record voice | Stage 5 | Artefact VoiceRecorder |
| I06 | Play voice | Stage 5 | Artefact DeskAudio |
| I07 | Mind map | Stage 5 | Artefact MindMap |
| I08 | Photo editor | Stage 5 | Artefact PhotoEditor |
| I09 | Scan a QR code | Stage 5 | Artefact QrScanner |
| I10 | Scanned link | Stage 5 | Artefact ScannedWebLink |
| I11 | Make a QR code | Stage 5 | Artefact QrEditor |
| I12 | My QR codes | Stage 5 | Artefact QrLibrary |
| I13 | Saved links | Stage 5 | Artefact SavedLinks |
| I14 | Home-screen widgets | Stage 5 | Artefact widget |
| I15 | Language | Stage 5 | Artefact strings |
| I16 | Note folders | Stage 5 | Artefact DeskFolders |
| I17 | My QR, batch and history | Stage 5 | Artefact QrOrganizer, MyQrSheet |

## Settings, updates and developer

| Id | Screen | Stage | From |
|---|---|---|---|
| J01 | Settings | Stage 2 | approved settings |
| J02 | Settings search | Stage 2 | settings_pages |
| J03 | Appearance | Stage 2 | settings_pages |
| J04 | Pick a colour | Stage 2 | ColorPickerDialog |
| J05 | Glass and motion | Stage 2 | Artefact GlassMotionSettings |
| J06 | Start screen | Stage 2 | settings_pages |
| J24 | Opening files | Stage 2 | Artefact PreferredApps |
| J07 | Lock and privacy | Stage 2 | approved settings |
| J25 | Save files to | Stage 2 | approved settings |
| J26 | Signatures | Stage 3 | approved settings |
| J27 | Developer mode, taps left | Stage 2 | approved developer-unlock |
| J08 | Auto-lock time | Stage 2 | settings_pages |
| J09 | Confirm to remove PIN | Stage 2 | settings_screen |
| J10 | About | Stage 2 | approved settings |
| J11 | Licences | Stage 2 | new (required by reused code) |
| J12 | Update available | Stage 2 | UpdateAvailableDialog |
| J13 | Downloading update | Stage 2 | UpdateProgressDialog |
| J14 | Update failed | Stage 2 | update_dialogs |
| J15 | Enable developer mode | Stage 2 | approved developer-unlock |
| J16 | Developer tools | Stage 2 | approved settings |
| J17 | Encryption key | Stage 2 | developer_screen |
| J18 | Logs | Stage 2 | DebugLogsScreen |
| J19 | Database tables | Stage 2 | developer_screen |
| J20 | Edit or delete a record | Stage 2 | developer_screen |
| J21 | Export database | Stage 2 | developer_export |
| J22 | Installing update | Stage 2 | InvocationDialog |
| J23 | Already up to date | Stage 2 | settings_screen |
| J28 | Settings, no lock set | Stage 2 | settings_pages |
| J29 | Update you must install | Stage 2 | update_dialogs |
| J30 | Wrong developer password | Stage 2 | approved developer-unlock |
| J31 | Log settings | Stage 2 | developer_screen |
| J32 | Reading and opening files | Stage 2 | Artefact SettingsScreen |
| J33 | Confirm before changing the question | Stage 2 | passwordpdf issue 7 |

## Feedback and states

| Id | Screen | Stage | From |
|---|---|---|---|
| M01 | Message after an action | Stage 2 | Artefact GlassToast |
| M02 | Undo after removing | Stage 2 | Artefact GlassToast |
| M03 | Loading a list | Stage 2 | new |
| M04 | Refreshing folders | Stage 2 | document_dashboard_screen |
| M05 | Nothing matches | Stage 2 | dashboard_list |
| M06 | Password copied | Stage 2 | PasswordManagerScreen |
| M07 | Could not save | Stage 2 | new |
| M08 | Notifications | Stage 2 | export_queue_service, main |

## Ideas from PDFChef

| Id | Screen | Stage | From |
|---|---|---|---|
| K01 | Compare two PDFs | Parked | PDFChef |
| K02 | Clean hidden information | Parked | PDFChef |
| K03 | Remove blank pages | Undecided | PDFChef |
| K04 | Document info | Undecided | PDFChef |
| K05 | Header and footer | Undecided | PDFChef |
| K06 | Make fillable | Undecided | PDFChef |
| K07 | Extract images | Parked | PDFChef |
| K08 | Batch processing | Parked | PDFChef |
| K09 | Invoice, receipt, quote | Undecided | PDFChef |

## Local AI (switched off today, parked)

| Id | Screen | Stage | From |
|---|---|---|---|
| L01 | AI studio | Parked | AiStudioScreen |
| L02 | Manage AI models | Parked | AiModelManagementDialog |
| L03 | Approve a model download | Parked | AiModelApprovalDialog |
| L04 | Pick a library PDF | Parked | AppLibraryPdfPicker |
| L05 | AI diagnostics | Parked | AiDiagnosticsScreen, _ChunksInspectorSheet |
| L06 | Prompt management | Parked | AiPromptManagementScreen |
| L07 | Rename or delete a chat | Parked | AiStudioScreen |
| L08 | Protected PDF in AI | Parked | AiStudioScreen |
| L09 | Indexed documents and models | Parked | AiDiagnosticsScreen |
| L10 | Export diagnostics | Parked | AiDiagnosticsScreen |
| L11 | Reset, roll back or delete a prompt | Parked | AiPromptManagementScreen |
