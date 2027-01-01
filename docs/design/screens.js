// "# section", then "@id|name|stage|Flutter source or origin", then one part per line (see kit.js).
const SCREENS = `
# Opening and lock
@A01|Opening|Stage 2|animated_splash_logo
gap
big lock|PaperVault|Your papers and passwords, on your phone
gap
@A02|Welcome|Stage 2|Artefact onboarding
gap
big file|All your documents|Read, sign and tidy PDFs, Word and Excel without an account
gap
btn Continue
@A03|Bring your data|Stage 1|new
big cloud|Coming from PDF Manager?|Restore your backup from Google Drive or a file
btn Restore from Google Drive
btn2 Restore from a file
btn2 Start fresh
@A04|Allow file access|Stage 2|permission_service
gap
big folder|See the files on this phone|Needed to list and open documents. Nothing is uploaded
btn Grant permission
btn2 Not now
gap
@A05|What's new|Stage 2|WhatsNewDialog
top |Home
dialog Updated to v2.0
row star|Faster reader|Opens large files sooner
row cloud|Drive backup|Restores your old backups
btn Awesome!
@A06|Fingerprint lock|Stage 2|BiometricLockScreen
gap
big finger|PaperVault is locked|Touch the sensor to open
btn2 Use PIN
gap
@A07|Enter PIN|Stage 2|PinEntryScreen, approved home-and-lock
big lock|Enter PIN|Enter your PIN
pin 2
btn2 Use fingerprint
@A08|Set a PIN|Stage 2|PinPage
top back|Set PIN
text Choose 4 digits. Enter them twice.
pin 3
@A12|Wrong PIN|Stage 2|approved home-and-lock
big lock|Enter PIN|Wrong PIN. 3 attempts left
pin 0
btn2 Use fingerprint
@A13|Confirm PIN|Stage 2|approved home-and-lock
top back|Confirm PIN
text Enter it once more
pin 1
@A09|Security question|Stage 2|security_question_service
top back|Security question
text Asked before a saved password is shown or copied.
field Question|What was the name of your first school?  ▾
field Answer|••••••
btn Save question
@A10|Leave the app|Stage 2|main
top |Home
dialog Exit app
text Do you want to close the application?
btn2 Cancel
btn Leave
@A14|Choose a question|Stage 2|security_question_service
top back|Security question
sheet Select question
opt First school*|Mother's maiden name|Childhood nickname|City you were born in|First car or bike|First pet|Favourite childhood food|Custom question
btn OK
@A15|Too many wrong PINs|Stage 2|proposed, pin_entry_screen
big lock|Too many attempts|Try again in 30 seconds
prog 50|15 seconds left
btn2 Use fingerprint
@A16|Allow notifications|Stage 2|permission_service
gap
big warn|Show progress while you work|Exports, compression and files that already exist
btn Allow
btn2 Not now
gap
# Home, library and files
@B01|Home|Stage 2|approved home-and-lock
h Home
tools Scan:cam|Import:plus|Merge:copy|Unlock:lock
tools Files:folder|Notes:pen|Tools:grid|QR:qr
sec Favourites
row PDF|Rent agreement.pdf|PDF · Tax|star
sec Recent
row PDF|Bank statement.pdf|PDF · Download · locked|star
row PDF|Salary slip.pdf|PDF · Download · locked|star
row XLS|Expenses.xlsx|XLSX · Documents|star
dock home:Home*|folder:Library|key:Passwords|gear:Settings
@B52|Home, nothing yet|Stage 2|approved home-and-lock
h Home
tools Scan:cam|Import:plus|Merge:copy|Unlock:lock
big star|Nothing here yet|Files you open and mark as favourite appear here
dock home:Home*|folder:Library|key:Passwords|gear:Settings
@B02|Create menu|Stage 2|Artefact CreateDock
h Home
sheet Add
row file|Add existing documents|PDF, Word, Excel
row cam|Scan a document|
row IMG|Images to PDF|Scan or combine photos
tools Folder:folder|Password:key|Note:pen|List:check|Voice:mic|Mind map:copy|Scan QR:qr|Text PDF:file
@B03|Main navigation|Stage 2|approved home-and-lock
h Home
text Home, Library, Passwords and Settings. Library switches between My Library and On Phone.
gap
dock home:Home*|folder:Library|key:Passwords|gear:Settings
@B04|Library, grid|Stage 2|approved library-and-pdf
top |Library|check,sort,more
search Search library
seg My Library*|On Phone
chips Type ▾|Modified ▾|Size ▾
sort Date ↓|grid
sec Folders
dirs Tax:4 items:more|Bills:9 items:undo
sec Files
tiles TXT:Rent agreement:PDF · 1.2 MB|LOCK:Bank statement:PDF · 220 KB|DOC:Cover letter:DOCX · 38 KB
fab Add
dock home:Home|folder:Library*|key:Passwords|gear:Settings
@B05|Library, list|Stage 2|approved library-and-pdf
top |Library|check,sort,more
search Search library
seg My Library*|On Phone
chips Type ▾|Modified ▾|Size ▾
sort Date ↓|grid
sec Folders
dirs Tax:4 items:more|Bills:9 items:undo
sec Files
row PDF|Rent agreement|PDF · 1.2 MB · 24 Dec · ● new|star more
row PDF|Bank statement|PDF · 220 KB · locked|more
fab Add
dock home:Home|folder:Library*|key:Passwords|gear:Settings
@B06|Empty library|Stage 2|dashboard_list
top back|My Library
big folder|No documents yet|Create folders and add documents
btn Create your first folder
@B07|Inside a folder|Stage 2|dashboard_list
top back|Bank|check,sort,more
search Search Bank
chips Type ▾|Modified ▾|Size ▾
sort Date ↓|grid
dirs Old years:12 items:more
row PDF|Statement April|251 KB · ● new|more
row PDF|Statement March|240 KB|star more
row PDF|Old lease|Missing from device|more
fab Add
@B08|Synced folder menu|Stage 2|dashboard_list
top back|Library|more
row DIR|Downloads (synced)|42 items|more
menu Sync now:undo|Export as ZIP:share|File info:eye|Favorite:star|Select:check|Delete:trash
@B09|File options|Stage 2|Artefact FileMenu
top back|My Library
row PDF|Statement March.pdf|240 KB|more
quick Open with:share|Share:share|Print:file
menu Rename:pen|Edit PDF:pen|Read aloud:play|Export as:file|Compress:folder|Set password:lock|Move to folder:folder|File info:file|Copies:copy|Favorite:star|Duplicate:copy|Copy file name:copy|Select:check|Delete:trash
@B10|Choosing in the library|Stage 2|approved library-and-pdf
top x|3 selected|check
sec Folders
dirs Tax:4 items:check|Bills:9 items
sec Files
row PDF|Rent agreement|PDF · 1.2 MB · 24 Dec|check
row PDF|Bank statement|PDF · 220 KB · 20 Dec|check
row DOC|Cover letter|DOCX · 38 KB · 18 Dec
dock eye:Open|share:Share|folder:Move 3|trash:Delete|more:More
@B45|More for several files|Stage 2|dashboard_actions
top x|3 selected|check
row PDF|Statement March.pdf|240 KB|check
sheet 3 files
row eye|Open in tabs|All three, in PaperVault
row share|Share|Send to another app
row copy|Export as ZIP|
row file|Compress|
row folder|Combine into one PDF|
row star|Favorite|
@B11|On Phone|Stage 2|approved library-and-pdf
top |On Phone|check,sort,undo
search Search this phone
seg My Library|On Phone*
chips PDF ▾|Modified ▾|Size ▾
chips Folders
sort Date ↓|grid
sec Today
row PDF|Insurance|PDF · 3.4 MB · Download|plus more
row PDF|Salary slip|PDF · 96 KB · in library|check more
sec Yesterday
row XLS|Expenses|XLSX · 84 KB · Documents|plus more
row folder|All files on this phone|Open the file manager
text Opening a file also adds it to the library.
dock home:Home|folder:Library*|key:Passwords|gear:Settings
@B53|Choosing on the phone|Stage 2|approved library-and-pdf
top x|2 selected|check
sec Today
row PDF|Insurance|PDF · 3.4 MB · Download|check
row PDF|Salary slip|PDF · 96 KB · Download|check
row XLS|Expenses|XLSX · 84 KB · Documents
dock plus:Add to library|trash:Delete permanently
@B12|Files menu|Stage 2|Artefact FilesScreen
top back|On Phone|more
row PDF|Invoice 0412.pdf|120 KB|more
menu Sort by name:sort|All files:check|PDFs:file|Word:file|Spreadsheets:grid|Refresh:undo|Add a folder:plus
@B14|File options on the phone|Stage 2|Artefact FileMenu, AllDocumentsScreen
top back|On Phone
row PDF|Invoice 0412.pdf|Downloads · 120 KB|more
quick Open with:share|Share:share|Print:file
menu Add to library:plus|Rename:pen|Edit PDF:pen|Compress:folder|Set password:lock|File info:file|Select:check|Delete:trash
@B46|Open with another app|Stage 2|Android chooser
top back|On Phone
sheet Open with
row file|Drive PDF Viewer|
row file|WPS Office|
row file|Adobe Acrobat|
row lock|PaperVault|
btn Just once
btn2 Always
@B51|Share|Stage 2|Android share sheet
top back|My Library
sheet Share
row file|Statement March.pdf|240 KB
chips WhatsApp|Gmail|Drive|Bluetooth|More
@B15|Recent|Stage 2|RecentDocumentsScreen
top back|Recent documents|trash
sec Today
row PDF|Statement March.pdf|10:12|more
row XLS|Budget.xlsx|09:40|more
sec Yesterday
row DOC|Letter.docx|18:05|more
@B16|Clear history|Stage 2|RecentDocumentsScreen
top back|Recent documents
big file|No recent documents|Documents you open will appear here
dialog Clear history
text Removes the list only. Files stay.
btn2 Cancel
danger Clear
@B17|Search|Stage 2|approved library-and-pdf
search rent
tabs Names*
chips Type ▾|Modified ▾|Size ▾
sec Folders
dirs Rent receipts:12 items
sec Files
row PDF|Rent agreement|PDF · 1.2 MB · Tax|
row PDF|Rent receipt March|PDF · 80 KB · Rent receipts|
text "Inside files" appears as a second tab when the AI features are on.
@B18|Sort by|Stage 2|approved password-conflicts-tools
top back|Library
sheet Sort by
opt Name|Date modified*|Date created|Size
@B19|Filter menu|Stage 2|filter_menu
top back|My Library
chips PDF*|This week
menu All types:file|PDF:check|Word:file|Excel:grid|CSV:grid|Favorites:star
@B20|Move to folder|Stage 2|folder_selection_dialog
top back|Move 2 items
seg App library*|Phone
opt No folder, top of the library|▾ Tax, 4 items*|    2025, 2 items|▸ Bills, 9 items
btn2 New folder
gap
btn2 Cancel
btn Move here
@B21|New folder|Stage 2|FolderSelectionDialog
top back|My Library
dialog New folder
field Folder name|Taxes 2026
btn2 Cancel
btn Create
@B22|Rename file|Stage 2|dashboard_actions
top back|Library
dialog Rename file
field File name|Statement March.pdf
btn2 Cancel
btn Rename
@B23|Files already added|Stage 2|DuplicateFilesDialog
top back|My Library
dialog Files already exist
row PDF|Deed.pdf|In Home
text Tap one to go to its folder
btn2 Cancel
btn Import anyway
@B24|Several names already taken|Stage 2|approved password-conflicts-tools
top x|3 already exist here
text In the folder "Tax"
row check|Select all (3)||on
row folder|Receipts|Folder|check
row PDF|Return 2025.pdf|File · 420 KB|check
row PDF|Form 16.pdf|File · 180 KB|check
sec For the selected
seg Skip*|Rename|Overwrite
btn Apply to 3
@B25|Cancel the move|Stage 2|ConflictResolutionDialog
top back|My Library
dialog Cancel resolution?
text Nothing will be moved or added.
btn2 Stay
danger Cancel operations
@B26|File already exists|Stage 2|sheets
top back|Tax
sheet File already exists
text "Return 2025.pdf" is already in this folder.
row copy|Keep both|Rename the new one
row undo|Overwrite|The old one is deleted
row x|Skip|Leave this one, carry on with the rest
btn2 Cancel
@B54|Rename to move|Stage 2|approved password-conflicts-tools
top back|Library
sheet Rename to move
text A folder named "Receipts" already exists there.
field New folder name|Receipts (2)
btn2 Cancel
btn Rename and move
@B27|Folder already exists|Stage 2|dashboard_import
top back|My Library
dialog Folder already exists
field New folder name|Receipts (2)
btn2 Rename existing folder
btn Rename and import
@B28|Import the Download folder|Stage 2|dashboard_import
top back|Library
dialog Import Download folder?
note Only files directly inside it are taken. Subfolders are skipped.
btn2 Cancel
btn2 Pick a specific folder
btn Import folder
@B29|Importing|Stage 2|dashboard_import
top |Importing "Receipts"
big folder|Importing files|42 of 130
prog 32|Copying nothing, listing only
btn2 Cancel
@B30|Delete synced folder|Stage 2|dashboard_list
top back|My Library
dialog Delete synced folder?
text The folder is imported from your device. Files on the phone stay.
btn2 Cancel
danger Delete
@B31|Delete items|Stage 2|approved password-conflicts-tools
top x|3 selected
sheet Delete 3 items?
text They are removed from your library.
row check|Also delete from this phone|If ticked, the files cannot be brought back|off
btn2 Cancel
danger Delete
@B32|Delete for good, locked|Stage 2|DeleteConfirmationDialog
top x|2 selected
dialog Final confirmation
note Delete permanently? This cannot be undone.
btn2 Cancel
danger Delete forever (wait a moment)
@B33|Removed files|Stage 2|RemovedFilesScreen
top back|Removed files
text No longer on the phone
row PDF|Old lease.pdf|Was in Downloads|trash
row DOC|Draft.docx|Was in Documents|trash
btn2 Clear all
@B34|Recently deleted|Stage 2|Artefact RecentlyDeleted
top back|Recently deleted
text Kept 30 days, then removed
row PDF|Ticket.pdf|29 days left|undo
btn2 Empty now
@B35|File information|Stage 2|approved file-information
top back|File information
big file|Lease.pdf|PDF · 1.2 MB
row lock|No password|Security
row file|12 Dec 2026, 10:42|Created
row file|24 Dec 2026, 18:05|Modified
row folder|Download/Tax/Lease.pdf|Location
row copy|Only in this location|Copies
btn Open file
@B55|Protected file with copies|Stage 2|approved file-information
top back|File information
big lock|Bank statement.pdf|PDF · 220 KB
row lock|Password protected|Security
row file|1 Aug 2026, 14:00|Created
row file|20 Dec 2026, 11:30|Modified
row folder|Download/Bank statement.pdf|Location
row copy|Found in 3 places|Copies|›
btn Open file
@B56|Missing file|Stage 2|approved file-information
top back|File information
big warn|Old invoice.pdf|PDF · size not known
note File not found on this phone
row file|1 Aug 2026, 14:00|Created
row file|1 Aug 2026, 14:00|Modified
row folder|Download/Old invoice.pdf|Last location
row copy|Only in this location|Copies
@B36|Copies|Stage 2|approved file-information
top back|Copies
row lock|Bank statement.pdf|Found in 3 places
row folder|Tax|Modified today|›
row folder|Bills|Modified 3 days ago|›
row folder|Unorganised files|Modified 3 Nov|›
text Tap one to go to that folder.
@B37|Same name in many places|Stage 2|main
top back|Open
sheet "Statement.pdf" is in 2 places
row folder|Bank|240 KB · Today
row folder|Downloads|240 KB · March
@B38|Export as ZIP|Stage 2|dashboard_export
top x|3 selected
dialog Export selected items
row lock|Protect with password||on
field ZIP password|••••••••
row file|Remove password from PDFs||off
btn2 Cancel
btn Export
@B39|Export progress|Stage 2|ExportProgressScreen
top back|Export progress|sort,trash
chips All 4*|Queued 1|In progress 1|Completed 1|Error 1
row file|Bank.zip|Done · 4.2 MB|share trash
row file|Home.zip|Packing 12 of 40|x
prog 30|30%
row warn|Tax.zip|Interrupted by app restart|trash
btn2 Clear finished
@B40|Compress several|Stage 3|dashboard_export, batch_compress
top x|4 selected
dialog Compress PDFs
text Saves smaller copies. Originals are not changed.
opt Balanced*|Smallest|For upload limits
btn2 Cancel
btn Compress
@B41|File shared to the app|Stage 2|incoming_file
top |Incoming
big file|Invoice.pdf|Received from another app
btn Open
btn2 Add to library
@B42|Open tabs|Stage 2|Artefact tabs
top x|3 open|plus
thumbs Statement*|Letter|Budget
btn2 Close all
@B43|Quick Preview|Stage 2|Artefact QuickPreview
text Chat app behind, dimmed and blurred
preview Invoice 0412|PDF · 2 pages · 120 KB
btn Open
@B47|Preview menu|Stage 2|Artefact QuickPreview
preview Invoice 0412|PDF · 2 pages · 120 KB
menu Share:share|Save a copy:file|Open with:eye
btn Open
@B48|Preview, locked file|Stage 2|Artefact QuickPreview
sheet Quick Preview
big lock|Enter the password|Your saved passwords did not open it
field Password|
btn Unlock
btn2 Saved passwords
@B49|Preview, cannot open|Stage 2|Artefact QuickPreview
sheet Quick Preview
big warn|Cannot show this file|It may be damaged
btn Close
@B50|Preview, loading|Stage 2|Artefact QuickPreview
sheet Quick Preview
skeleton 4
@B44|Launcher shortcuts|Stage 2|launch_shortcuts
gap
sheet PaperVault
row cam|Scan|
row plus|Add document|
row key|Passwords|
@B57|Cannot open a shared file|Stage 2|IncomingFiles
top back|Incoming
big warn|Couldn't open that file|Unreadable, unsafe or a type PaperVault does not handle
btn2 Close
@B58|Library menu|Stage 2|document_dashboard_screen
top back|Library|more
menu New folder:plus|Import folder:folder|Removed files:trash|Sync all folders:undo|Export progress:share
@B59|Job running, library header|Stage 2|document_dashboard_screen
top back|Library|share
prog 40|Compressing 2 of 5
row PDF|Rent agreement|PDF · 1.2 MB|more
toast Export started in background|View
@B60|Library could not be read|Stage 2|main, document_service
top |Library
note Your library could not be read. Changes will not be saved.
text Or: it was restored from an older copy. Check recent changes.
btn Restore a backup
btn2 Continue
@B61|Rename folder|Stage 2|dashboard_list
top back|Library
dialog Rename folder
field Folder name|Bank
btn2 Cancel
btn Rename
@B62|Delete folders|Stage 2|dashboard_actions
top x|2 selected
sheet Delete 2 folders?
text They leave your library. Files on the phone stay.
btn2 Cancel
danger Delete
@B63|Delete permanently, first warning|Stage 2|DeleteConfirmationDialog
top x|2 selected
dialog Delete permanently?
text The files are removed from this phone.
btn2 Cancel
danger Delete
@B64|Job results|Stage 2|batch_compress, export_queue_service
top back|Result
row check|3 files made smaller|38% saved
row warn|Signed.pdf left out|It has a signature
row warn|Locked.pdf left out|No saved password
row lock|Bank.pdf kept its password|In the ZIP
btn Done
@B65|Already imported folder|Stage 2|dashboard_import
top back|Library
dialog Folder already synced
text "Receipts" is already imported.
btn OK
@B66|Import a folder|Stage 2|dashboard_import
top back|Library
dialog Import "Receipts"?
text All files and subfolders are brought in and kept in step.
btn2 Cancel
btn Import folder
@B67|Clear removed files|Stage 2|RemovedFilesScreen
top back|Removed files
dialog Clear all?
text The entries are removed from this list.
btn2 Cancel
danger Clear all
@B68|Already in your library|Stage 2|main
top back|Invoice.pdf
toast Opened your library copy in Bank|Show
page Invoice
@B69|On Phone, by folder|Stage 2|all_documents_screen
top back|On Phone|undo
chips Folders*
crumbs Internal storage|Download
dirs Invoices:4 items|Tax:1 item
row PDF|Insurance|PDF · 3.4 MB|plus more
# File manager
@N01|Storage|Stage 2|new
top back|Files|search
row folder|Internal storage|86 GB free of 128 GB
prog 33|42 GB used
row folder|SD card|21 GB free of 64 GB
sec Quick places
cards Sky:Downloads:312 files|Butter:Documents:PDF, Word, Excel|Orchid:Images:1,204|Sage:Recent:Last 100
row trash|Recycle bin|3 items
@N02|Folder, grid|Stage 2|file_system_browser
search Search in Download
tabs Folder*|Recent|Documents
crumbs Internal storage|Download
chips Type ▾|Modified ▾|Size ▾
sort Name ↑|sort
sec Folders
dirs Invoices:4 items|Tax:1 item
sec Files
tiles TXT:Rent agreement:PDF · 1.2 MB:o|LOCK:Bank statement:PDF · 220 KB:o|XLS:Expenses:XLSX · 84 KB:o
tiles ZIP:Photos:ZIP · 14 MB:o|IMG:Receipt:JPG · 2 MB:o|APK:Installer:APK · 28 MB:o
dock back:Back|plus:New|more:More
@N03|Folder, list|Stage 2|file_system_browser
search Search in Download
tabs Folder*|Recent|Documents
crumbs Internal storage|Download
chips Type ▾|Modified ▾|Size ▾
sort Name ↑|grid
sec Folders
row DIR|Invoices|4 items|more
row DIR|Tax|1 item|more
sec Files
row PDF|Rent agreement|PDF · 1.2 MB · 24 Dec|more
row PDF|Bank statement|PDF · 220 KB · locked|more
row ZIP|Photos|ZIP · 14 MB · 18 Dec|more
@N04|Recent files|Stage 2|file_system_browser
search Search in recent files
tabs Folder|Recent*|Documents
chips Type ▾|Modified ▾|Size ▾
sort Date ↓|grid
sec Today
row PDF|Invoice 0412|PDF · 120 KB · Download|more
row IMG|Receipt|JPG · 2 MB · Camera|more
sec Yesterday
row DOC|Notes|DOCX · 20 KB · WhatsApp|more
@N05|All documents|Stage 2|file_system_browser
search Search in documents
tabs Folder|Recent|Documents*
chips Type ▾|Modified ▾|Size ▾
sort Name ↑|grid
sec Files
row PDF|Bank statement|PDF · 220 KB · Download|more
row XLS|Expenses|XLSX · 84 KB · Documents|more
row PDF|Form 16|PDF · 300 KB · Phone storage|more
@N06|Search in a folder|Stage 2|file_system_browser
search rent
tabs Folder*|Recent|Documents
chips Type ▾|Modified ▾|Size ▾
sec Files
row PDF|Rent agreement|PDF · 1.2 MB · 24 Dec|more
@N07|Type filter|Stage 2|file_system_browser
search Search in Download
tabs Folder*|Recent|Documents
chips Type ▾|Modified ▾|Size ▾
menu Any type:check|PDF:file|Word:file|Excel:grid|Images:eye|Archives:folder
@N08|Date and size filters|Stage 2|file_system_browser
search Search in Download
tabs Folder*|Recent|Documents
chips PDF ▾|This week ▾|Over 10 MB ▾
sheet Modified and size
sec Modified
opt Any time|This week*
sec Size
opt Any size|Over 10 MB*
btn Apply
@N09|Sort files|Stage 2|file_system_browser
search Search in Download
sheet Sort by
opt Name*|Date|Size
text Tap the same choice again to turn the order round
@N10|Folder menu|Stage 2|file_system_browser
search Search in Download
tabs Folder*|Recent|Documents
menu New folder:plus|Select all:check|Show hidden files:eye|Refresh:undo|Storage:folder
@N11|Hidden files shown|Stage 2|file_system_browser
search Search in Download
crumbs Internal storage|Download
sec Folders
row DIR|.thumbnails|Hidden · 210 items|more
sec Files
row TXT|.nomedia|Hidden · 0 B|more
toast Hidden files are shown|Hide
@N12|Choosing in the file manager|Stage 2|file_system_browser
top x|2 selected|check
tabs Folder*|Recent|Documents
sec Files
tiles TXT:Rent agreement:PDF · 1.2 MB:x|LOCK:Bank statement:PDF · 220 KB:x|XLS:Expenses:XLSX · 84 KB:o
dock copy:Copy|folder:Move|share:Share|trash:Delete|more:More
@N13|More for chosen files|Stage 2|new
top x|2 selected|check
sheet 2 files
row plus|Add to library|
row eye|Open in tabs|
row folder|Compress to ZIP|
row file|Combine into one PDF|
row pen|Rename all|
row file|Details|2 files · 1.4 MB
@N14|File options in Files|Stage 2|new, Artefact FileMenu
top back|Download
row PDF|Rent agreement.pdf|1.2 MB|more
quick Open with:share|Share:share|Print:file
menu Add to library:plus|Rename:pen|Copy:copy|Move:folder|Compress:folder|Set password:lock|Details:file|Delete:trash
@N15|Folder options|Stage 2|new
top back|Download
row DIR|Invoices|4 items|more
menu Open:eye|Add to library:plus|Rename:pen|Copy:copy|Move:folder|Compress:folder|Details:file|Delete:trash
@N16|New folder|Stage 2|new
top back|Download
dialog New folder
field Folder name|Receipts
btn2 Cancel
btn Create
@N17|Rename|Stage 2|new
top back|Download
dialog Rename file
field File name|Rent agreement 2026.pdf
btn2 Cancel
btn Rename
@N18|Choose where to copy or move|Stage 2|new
top x|Copy 2 files|plus
seg App library|Phone*
crumbs Internal storage|Documents
row DIR|Work|12 items
row DIR|Personal|3 items
gap
btn Paste here
btn2 Cancel
@N19|Copying|Stage 2|new
top back|Documents
big copy|Copying 2 files|Rent agreement.pdf
prog 60|1 of 2 · 0.8 of 1.4 MB
btn2 Run in background
danger Stop
@N20|Same name while copying|Stage 2|new
top back|Documents
sheet File already exists
row PDF|Rent agreement.pdf|Already in Documents
opt Keep both*|Replace|Skip
row check|Do this for all 2||off
btn Continue
@N21|Delete from the phone|Stage 2|new
top x|2 selected
dialog Delete 2 files?
text They go to the recycle bin for 30 days.
row trash|Delete for good instead||off
btn2 Cancel
danger Delete
@N22|Details|Stage 2|new
top back|Details
big folder|Invoices|4 items · 2.3 MB
row folder|Location|Internal storage/Download
row file|Modified|24 Dec 2026, 18:05
row eye|Hidden|No
@N23|A file PaperVault cannot open|Stage 2|AllDocumentsScreen
top back|Download
sheet Photos.zip
row folder|Extract here|
row share|Open with another app|
row share|Share|
@N24|Inside a ZIP|Stage 2|new
top back|Photos.zip|more
row IMG|Beach.jpg|2.1 MB
row IMG|Family.jpg|1.8 MB
row PDF|Tickets.pdf|90 KB
btn Extract all
@N25|Extract to|Stage 2|new
top x|Extract to|plus
seg App library|Phone*
crumbs Internal storage|Download
row DIR|Photos|Will be created
btn Extract here
@N26|Choose files to add|Stage 2|FileSystemBrowser
top x|2 selected|check
tabs Folder*|Recent|Documents
crumbs Internal storage|Download
sec Files
tiles TXT:Rent agreement:PDF · 1.2 MB:x|LOCK:Bank statement:PDF · 220 KB:x|XLS:Expenses:XLSX · 84 KB:o
btn Import 2 files
@N27|Choose a folder|Stage 2|FileSystemBrowser
search Search in Download
crumbs Internal storage|Download
sec Folders
row DIR|Invoices|4 items
row DIR|Tax|1 item
gap
btn Use this folder (Download)
@N28|Choose one file to merge|Stage 2|FileSystemBrowser, viewer_tools
search Search in Download
tabs Folder*|Recent|Documents
tiles TXT:Rent agreement:PDF · 1.2 MB:o|TXT:Form 16:PDF · 300 KB:x|TXT:Lease:PDF · 900 KB:o
btn Merge
@N29|Allow access to all files|Stage 2|FileSystemBrowser
top back|Files
big folder|Storage permission required|Turn on "All files access" so your files can be listed
btn Open Android settings
@N30|Empty folder|Stage 2|file_system_browser
search Search in Bills
crumbs Internal storage|Bills
big folder|No files found|
btn2 New folder
@N31|Folder Android keeps closed|Stage 2|new
search Search in Android
crumbs Internal storage|Android|data
big lock|Android does not allow this|Other apps keep their own data here
btn2 Back
@N32|SD card|Stage 2|file_system_browser
search Search in SD card
crumbs SD card
row DIR|Movies|14 items|more
row PDF|Manual.pdf|3 MB|more
@N33|Loading a folder|Stage 2|file_system_browser
search Search in Download
crumbs Internal storage|Download
skeleton 6
@N34|Moved, with Undo|Stage 2|new
search Search in Download
row PDF|Form 16|PDF · 300 KB|more
gap
toast Moved 2 files to Documents|Undo
@N35|Recycle bin|Stage 2|new
top back|Recycle bin
text Kept 30 days, then removed
row PDF|Old draft.pdf|29 days left · Download|undo
row IMG|Blur.jpg|12 days left · Camera|undo
danger Empty bin
@N36|Choose a PDF first|Stage 2|home_screen
search Search PDFs
tabs Folder*|Recent|Documents
row PDF|Rent agreement|PDF · 1.2 MB
row PDF|Bank statement|PDF · locked
# Passwords
@C01|Password list|Stage 2|PasswordManagerScreen
top back|Passwords|cloud
search Search names and tags
chips All*|Favorites|Banking|Tax|Work
row key|Bank statement|tags: Banking|star
row key|Tax portal|tags: Tax|more
row key|Payslip|no tags|more
dock plus:Add|cloud:Backup
@C02|No passwords yet|Stage 2|PasswordManagerScreen
top back|Passwords
big key|No passwords yet|Tap + to add a password
btn Add password
@C03|Add password|Stage 2|AddPasswordDialog
top back|Passwords
sheet Add new password
field Key name|Work documents
field Password|••••••••
field Confirm password|••••••••
field Tags (comma separated)|Banking, Tax
row star|Mark as favorite||off
btn Save
@C04|Name already used|Stage 2|AddPasswordDialog
top back|Passwords
dialog Password exists
text A password with this key name is already saved.
btn OK
@C05|Password details|Stage 2|PasswordManagerScreen
top back|Bank statement|star
field Password|••••••••   (hidden)
btn Copy password
btn2 Show password
sec Tags
chips Banking|Monthly
sec Password history (last 5)
row key|••••••••|Changed 2 Mar|copy
row key|••••••••|Changed 9 Jan|undo
@C06|Password menu|Stage 2|PasswordManagerScreen
top back|Passwords
row key|Bank statement|Banking|more
menu Copy password:copy|Toggle favorite:star|Rename:pen|Delete:trash
@C07|Rename password|Stage 2|PasswordManagerScreen
top back|Passwords
dialog Rename password key
field New key name|Gmail account
btn2 Cancel
btn Rename
@C08|Delete password|Stage 2|PasswordManagerScreen
top back|Passwords
dialog Delete password
text "Bank statement" and its history will be removed.
btn2 Cancel
danger Delete
@C09|Restore an old password|Stage 2|PasswordManagerScreen
top back|Bank statement
dialog Restore password
text Use the version changed on 9 Jan?
btn2 Cancel
btn Restore
@C10|Set up encryption key|Stage 2|_EncryptionKeySetupDialog
top back|Passwords
dialog Set up encryption key
text The Kotlin app locks passwords with the phone keystore. This stays only if old data needs it.
field Encryption key|
btn2 Generate random key
btn Set key
@C11|Saved passwords for a locked file|Stage 2|approved password-conflicts-tools
top back|Bank statement.pdf
big lock|This file needs a password|
sec Saved passwords
row key|Bank|Saved 12 Dec
row key|Work documents|Saved 3 Nov
btn Enter a new password
btn2 No password
btn2 Cancel
@C12|Enter a new password|Stage 2|PasswordSelectionDialog
top back|Statement.pdf
sheet Password required
field Password|••••••
row key|Save this password||on
field Name it|Work documents
text Saved only if it opens the file.
btn Open
btn2 Back to saved passwords
@C13|Already saved|Stage 2|PasswordSelectionDialog
top back|Statement.pdf
dialog Already saved
text This password is saved as "Bank statement".
btn Use "Bank statement"
btn2 Change what I typed
@C14|Password backup menu|Stage 2|PasswordManagerScreen
top back|Passwords|cloud
row key|Bank statement|tags: Banking|star
sheet Password backup
row share|Back up passwords|Locked with a passphrase
row undo|Restore passwords|You review changes first
@C15|Confirm it is you|Stage 2|PasswordManagerScreen
top back|Bank statement
sheet Confirm it is you
big finger|Authenticate to access password|
btn2 Cancel
@C16|Answer your question|Stage 2|security_question_service
top back|Bank statement
dialog Security verification
text What was the name of your first school?
field Answer|
btn2 Cancel
btn Verify
@C17|Passwords cannot be read|Stage 2|encryption_service, cloud_backup_screen
top back|Passwords
big warn|This phone's key cannot read your passwords|3 passwords are unreadable. Saving is off until you restore a backup
btn Restore a backup
@C18|Same password already saved|Stage 2|AddPasswordDialog
top back|Passwords
dialog Password exists
text This password is already saved as "Bank statement".
btn OK
# Backup and restore
@D01|Backup and restore|Stage 1|approved settings
top back|Backup and restore
sec Google Drive
row check|Connected|you@example.com · Disconnect
btn Back up now
sec Backups on Drive
row BAK|27 Dec, 09:10||Restore
row BAK|20 Dec, 18:42||Restore
sec File on this phone
row file|Back up to a file|Documents and settings|›
row share|Restore from a file|You review changes first|›
row key|Back up passwords|A separate file|›
row undo|Restore passwords|You review changes first|›
@D02|Set a passphrase|Stage 1|_PassphraseDialog
top back|Backup
dialog Backup passphrase
text Drive: 12 characters or more. Documents file: 8 or more. It cannot be recovered.
field Passphrase|••••••••••••
field Confirm passphrase|••••••••••••
btn2 Cancel
btn OK
@D03|Backup ready|Stage 1|password_manager_screen, settings_screen
top back|Backup
dialog Backup ready
text Save it to your device, or share it?
btn Save to device
btn2 Share
@D04|Pick a backup file|Stage 1|password_restore, settings_screen
search Search in Backup
crumbs Internal storage|Download|PDF Manager|Backup
row BAK|passwords-1798612200000.json|14 KB
row BAK|docs-settings-backup-2026-12-30T09-10-00.pwdbak|90 KB
@D05|Enter passphrase|Stage 1|_PassphraseDialog
top back|Restore
dialog Backup passphrase
field Passphrase|••••••••••••
btn2 Cancel
btn OK
@D06|Wrong passphrase or damaged|Stage 1|password_restore
top back|Restore
big warn|This backup could not be opened|Wrong passphrase or corrupted backup
btn Try again
@D07|Review passwords|Stage 1|restore_conflict_table
top back|Review restore
text Only the same password under another name is asked. New and changed ones are imported, changed ones as "name (2)".
chips Import all|Skip all
row key|Email|Same password as "Mail"|Skip
row key|Wi-Fi|Same password as "Router"|Rename
btn Restore
@D08|Rename on import|Stage 1|restore_conflict_table
top back|Review restore
dialog Rename on import
field New key name|Bank statement (2)
btn2 Cancel
btn OK
@D09|Review documents|Stage 1|approved settings, LibraryReviewScreen
top back|Review restore
sec How to restore
opt Add missing items, nothing is removed*|Choose items|Replace the library, asks first
row gear|Also replace app settings||off
text 3 folders and 24 files in this backup
btn Restore
btn2 Cancel
@D10|Replace the library|Stage 1|LibraryReviewScreen
top back|Review restore
dialog Replace the library?
text These 4 entries leave the library. Files stay on the phone.
row folder|Old receipts|Folder, 3 files
row file|Draft.docx|
btn2 Cancel
danger Replace
@D11|Restore done, undo|Stage 1|LibraryReviewScreen
top back|Restore
big check|Restored|42 documents, 8 recent, settings
btn2 Undo
btn Done
@D12|Drive, not connected|Stage 1|cloud_backup_views
top back|Google Drive
big cloud|Keep your data safe|Encrypted with your passphrase, in a hidden app folder. PDF files are not included
btn Connect Google Drive
@D13|Drive, connected|Stage 1|cloud_backup_views
top back|Google Drive|check
row cloud|Connected|name@example.com
btn Back up now
sec Backups
row BAK|2 Jan 09:10|This phone · 1.2 MB|check
row BAK|28 Dec 18:00|This phone · 1.1 MB
row BAK|20 Dec 12:30|Other phone (old app) · 900 KB
text PDF files are not included.
btn2 Restore
btn2 Disconnect
@D14|Signatures to include|Stage 1|CloudBackupScreen
top back|Google Drive
dialog Signatures to back up
row pen|My digital signature||on
row pen|Official signature||on
btn2 Cancel
btn Next
@D15|Working|Stage 1|cloud_backup_service
top back|Google Drive
big cloud|Backing up|Do not close the app
prog 70|Checking the upload
@D16|What to restore|Stage 1|CloudBackupScreen
top back|Google Drive
sheet What to restore
row folder|Documents and settings||on
row key|Passwords||on
row pen|Digital signature||on
row pen|Drawn signatures||off
btn Restore
@D17|Restore summary|Stage 1|restoreEach
top back|Google Drive
big check|Restore finished|
row key|Passwords|12 restored
row folder|Documents|42 added
row warn|Digital signature|Could not be restored
btn Done
@D18|Delete Drive backups|Stage 1|cloud_backup_screen
top back|Google Drive
dialog Delete selected (2)?
note One of these was made by another phone.
text They are removed from Google Drive for good. No backup will be left.
btn2 Cancel
danger Delete
@D19|No connection|Stage 1|drive_client
top back|Google Drive
big warn|Google did not answer|Check the connection
btn Try again
@D20|Choose what to restore|Stage 1|library_review_screen
top back|Choose items|check
row folder|Bank|6 files|check
row PDF|Deed.pdf|New|check
row PDF|Lease.pdf|Different file on this phone
text Replace is off when parts of the backup cannot be read.
btn Restore 2 items
@D21|Confirm before Drive|Stage 1|cloud_backup_screen
top back|Google Drive
sheet Confirm it is you
big finger|Authenticate to use your Drive backups|
btn2 Cancel
@D22|Drive passphrase|Stage 1|cloud_backup_screen
top back|Google Drive
dialog Backup passphrase
field Passphrase|••••••••••••
btn2 Cancel
btn OK
@D23|Sign out of Google access|Stage 1|cloud_backup_views
top back|Google Drive
dialog Disconnect Google Drive?
text Removing access in your Google account may delete the backups.
btn2 Cancel
danger Disconnect
# Reader
@E01|PDF viewer|Stage 2|approved library-and-pdf
top back|Rent agreement.pdf|search,more
page Rent agreement
pagenum 2 / 12
dock share:Share|file:Save|pen:Sign|copy:Fill|grid:All tools
@E14|Viewer with your most used tools|Stage 2|approved password-conflicts-tools
top back|Lease.pdf|search
page Lease
pagenum 1 / 4
dock folder:Compress|trash:Redact|share:Share|file:Print|grid:All tools
@E15|Dark reading|Stage 2|approved library-and-pdf
top back|Lease.pdf|search,more
photo White pages shown dark, text light
pagenum 1 / 4
dock share:Share|file:Save|eye:Light pages|grid:Tools
@E16|No saved password opens it|Stage 2|approved library-and-pdf
top back|Bank statement.pdf
big lock|This file needs a password|Your saved passwords did not open it
field Password|••••••  (tap the eye to show)
row key|Save this password||on
field Name it|Bank statement
btn Open
btn2 Choose a saved password
@E02|Viewer menu|Stage 2|viewer_file_actions
top back|Statement.pdf|more
page Account statement
menu Save:file|Share:share|Print:file|Read aloud:play|Comments:pen|View:eye|Reading mode:eye|File info:file|Open with:share|Remove password:lock
@E03|Find in document|Stage 2|pdf_viewer_screen
top back|Find|x
search balance · 2 of 7
page Account statement
mark balance
dock back:Previous|play:Next
@E04|Go to page|Stage 2|PageNavigationDialog
top back|Statement.pdf
dialog Go to page
field Page (of 12)|4
btn2 Cancel
btn Go
@E05|Pages and bookmarks|Stage 2|pdf_navigation_sheet, Artefact
top back|Statement.pdf
sheet Pages
chips Pages*|Bookmarks|Mine
thumbs 1|2*|3|4|5|6
row star|Bookmark this page|Add or remove your own
@E06|Attachments|Stage 3|pdf_attachments_sheet
top back|Statement.pdf
sheet Attached files
row file|invoice.xml|4 KB|share
row IMG|stamp.png|20 KB|share
btn Save all
@E07|Reading mode|Stage 2|Artefact ReadingMode
top back|Reading mode|gear
h Chapter one
text Text flows to the width of the screen, in a size you choose, on a calm background.
page Continued
@E08|Read aloud|Stage 2|Artefact ReadAloud
top back|Statement.pdf
page Account statement
mark This sentence is being read
chips 0.75x|1x*|1.5x|English ▾
dock undo:-15 s|play:Pause*|play:+15 s|x:Stop
@E09|Links and saved place|Stage 2|last_page
top back|Guide.pdf
chips Continued at page 7|First page
page Chapter 3
@E10|Damaged file|Stage 3|pdf_repair_file
top back|Broken.pdf
big warn|This file could not be opened|It may be damaged
btn Try to repair
@E11|File not found|Stage 2|pdf_viewer_screen
top back|Missing.pdf
big warn|File not found|It was moved or deleted
btn2 Back
@E12|Loading|Stage 2|pdf_viewer_screen
top back|Large.pdf
big file|Loading PDF|
prog 45|Page 1
@E13|XFA form|Stage 3|XfaActivity
top x|Application.pdf|check
text Tap a field on the form. Pinch to zoom 1 to 3 times.
page Application form
mark Tap to type
dock pen:Keyboard|search:Zoom|file:Save
@E17|Selected text|Stage 2|Artefact ViewerOverlays
top back|Statement.pdf
page Account statement
mark closing balance
dock copy:Copy|share:Translate|play:Read from here|pen:Mark up
@E18|Comments|Stage 3|Artefact CommentList
top back|Comments|plus
row pen|A. Rao|Check this figure|more
row pen|You|Done, see page 3|more
field Reply|
btn Post
@E19|Voice comment|Stage 3|Artefact VoiceSheet
top back|Statement.pdf
sheet Voice comment
wave 0:08
btn Add to page
@E20|View settings|Stage 2|Artefact ViewerSheets
top back|Statement.pdf
sheet View
opt Continuous*|Single page|Two pages
row lock|Lock brightness||off
row eye|Keep screen on||on
@E21|Hold on a page|Stage 3|Artefact PageMenu
top back|Statement.pdf
page Account statement
menu Add comment:pen|Add text:pen|Add picture:eye
@E22|Export highlights|Stage 3|Artefact ViewerSheets
top back|Statement.pdf
dialog Export highlights
opt Text*|Markdown
btn2 Cancel
btn Export
@E23|XFA, close without saving|Stage 3|XfaActivity
top x|Application.pdf
dialog Close without saving?
text A draft is kept if Android or auto-lock closes the form.
btn2 Keep editing
danger Close
@E24|Unlocking by itself|Stage 2|pdf_viewer_screen, password_candidates
top back|Bank statement.pdf
big lock|Opening|Trying your saved passwords
prog 60|3 of 5
@E25|Opened with a saved password|Stage 2|pdf_viewer_screen
top back|Bank statement.pdf|search,more
page Account statement
toast Unlocked with "Bank statement"|
dock share:Share|file:Save|pen:Sign|copy:Fill|grid:All tools
@E26|Wrong password|Stage 2|password_selection_dialog
top back|Bank statement.pdf
sheet Password required
field Password|••••
note That password does not open this file
row key|Save this password||off
btn Open
btn2 Back to saved passwords
# PDF tools and signing
@F01|All tools|Stage 3|approved password-conflicts-tools
top back|Lease.pdf
sheet All tools
sec Used most
tools Compress:folder|Redact:trash|Share:share|Print:file
sec Edit
tools Sign:pen|Certificate:key|Fill on page:copy|Form fields:grid|Text, date:pen|Highlight:star|Mark up:pen|Redact box:trash
sec Pages
tools Pages:grid|Go to page:play|Split:copy|Merge:copy|Watermark:cloud|Searchable:search|Shrink:folder|Organise:sort
sec Security and more
tools Password:lock|Signatures:check|Files inside:file|Repair:gear|Save:file|Export:share|Share:share|Print:file|Dark reading:eye|File info:file
@F42|Make searchable|Stage 3|pdf_searchable, approved library-and-pdf
top back|Scan.pdf
dialog Make searchable
text The text on each page is recognised on this phone and added to a copy.
btn2 Cancel
btn Start
@F02|Tools screen|Stage 3|Artefact ToolsScreen
top back|
h Tools
chips All*|Read|Create|Edit|Secure
cards Blush:Edit PDF:Text and pictures|Lavender:Fill and sign|Peach:New scan|Sky:Combine files|Butter:Comment|Sage:Read aloud|Orchid:Measure|Paper:Text to PDF
@F03|Edit text and pictures|Stage 3|Artefact Edit
top x|Edit|undo,check
page Agreement
mark Edit this paragraph
dock pen*:Text|IMG:Picture|plus:Add|trash:Delete
@F04|Highlight and note|Stage 3|viewer_tools
top back|Statement.pdf
page Account statement
sheet Add highlight and note
field Note (optional)|Check this amount
btn Add highlight
@F05|Draw on page|Stage 3|PenScreen, Artefact Tools
top x|Draw on page 2|undo,check
page Notes
mark ~ drawing ~
chips Black*|Red|Blue|Snap to shape
slider Thickness and opacity|40|2 pt · 100%
dock pen:Pen*|pen:Marker|grid:Ruler|trash:Erase
@F06|Sticky note|Stage 3|viewer_tools
top back|Statement.pdf
page Account statement
dialog Sticky note
field Note|Call the bank
btn2 Cancel
btn Place
@F07|Add to page|Stage 3|add_mark_dialog, Artefact FillSign
top back|Form.pdf
dialog Add to page
chips Text*|Date|Tick|Cross
chips Dot|Box|Line|Find fields
field Text|Sai Kumar
btn2 Cancel
btn Place
@F08|Place on the page|Stage 3|viewer_placement
top x|Page 2|check
text Drag to move. Drag the corner to resize.
page Form
mark Signature ◢
slider Size|55|
dock back:Previous page|play:Next page
@F09|Watermark and page numbers|Stage 3|stamp_dialog
top back|Statement.pdf
dialog Watermark and page numbers
field Watermark (optional)|COPY
row file|Page numbers||on
btn2 Cancel
btn Apply
@F10|Sign with|Stage 3|viewer_tools
top back|Form.pdf
sheet Sign with
row pen|My signature|Drawn
row key|My certificate|Digital signature
row file|A certificate file|.p12 or .pfx
@F11|Draw or choose a signature|Stage 3|SignaturePadDialog, Artefact FillSign
top back|Form.pdf
sheet Signature
chips Draw*|Type|Picture
pad Sign here
sec Saved signatures (fingerprint to use)
chips Official|Initials
row lock|Save encrypted for later||on
field Signature name|Official
btn Apply signature
@F12|Signature manager|Stage 3|SignatureManagerScreen
top back|Signatures|plus
row key|My certificate|Valid until 2029
row pen|Official|Added 2 Jan|more
row pen|Initials|Added 9 Dec|more
@F13|Unlock signatures|Stage 3|SignatureManagerScreen, developer_password_dialog
top back|Signatures
big lock|Saved signatures are locked|
btn Unlock
@F14|Rename or delete signature|Stage 3|SignatureManagerScreen
top back|Signatures
dialog Rename signature
field Signature name|Official
btn2 Cancel
btn Rename
danger Delete signature
@F15|Create my signature|Stage 3|my_signature_screen
top back|My certificate
field Name|Sai Kumar
field Email (optional)|
field Organisation (optional)|
field Password, 8 or more|••••••••
field Repeat password|••••••••
note This does not prove who you are, and is not a DSC.
btn Create my signature
btn2 Import a .p12 or .pfx
@F16|My certificate|Stage 3|my_signature_screen
top back|My certificate
big key|Sai Kumar|Valid until 2 Jan 2029
btn Save .p12 and .cer
btn2 I forgot its password
danger Delete
@F17|Certificate password|Stage 3|certificate_dialogs
top back|Form.pdf
dialog Certificate password
field Password|••••••
btn2 Cancel
btn OK
@F18|Where to show it|Stage 3|certificate_dialogs, Artefact DigitalSign
top back|Form.pdf
sheet Show the signature
opt In the signature box on page 3*|Show it on the page|Sign without showing anything
field Reason (optional)|
field Location (optional)|
btn Sign
@F19|Signature check|Stage 3|viewer_certificate, pdf_signature_check
top back|Signed.pdf
note Identity not checked. Tap for details
page Agreement
sheet Signatures
row check|Signed by A. Rao|Not changed since signing
row warn|Signed by B. Das|Changed after signing
btn2 Close
@F20|Lock for a person|Stage 3|certificate_unlock, pdf_pubsec
top back|Lock with certificate
row key|recipient.cer|Only this person can open it|x
btn2 Choose certificate
btn Save locked copy
@F21|Open a certificate-locked file|Stage 3|certificate_unlock
top back|Locked.pdf
big lock|Locked to a certificate|Open it with your certificate
btn Choose certificate
@F22|Fill form fields|Stage 3|PdfFormFillDialog
top back|Form.pdf
sheet Fill form fields
field Full name|Sai Kumar
field State|Telangana  ▾
opt Resident*|Non-resident
row check|Agree to terms||on
btn Apply and save copy
@F23|Tap to fill boxes|Stage 3|viewer_tap_fill, FieldBoxOverlay
top x|Fill|check
page Application form
mark Tap a box to type
btn Save copy
@F24|Type in a box|Stage 3|_FieldTextDialog
top x|Fill
dialog Text
field Value|Hyderabad
btn2 Cancel
btn OK
@F25|Merge warning|Stage 3|viewer_tools
top back|Combine files
dialog Flatten interactive content?
text Merging loses form fields, comments and bookmarks.
btn2 Cancel
btn Continue
@F26|Redact|Stage 3|viewer_redact
top x|Redact|plus
page Account statement
mark ██████████
note What is under a box is removed for good
btn Redact
@F27|Split PDF|Stage 3|SplitPdfDialog, Artefact
top back|Book.pdf
dialog Split PDF
text Total pages: 24
opt Page range*|Specific pages|Every N pages|At each bookmark
field From page|1
field To page|8
btn2 Cancel
btn Split
@F28|Organise pages|Stage 3|PagesScreen
top x|Organise pages|undo,check
thumbs 1|2*|3|4|5|6
dock undo:Turn|trash:Delete|plus:Insert|share:Extract|grid:Crop
@F29|Combine files|Stage 3|pdf_tools_service
top back|Combine files
text Drag to order
row PDF|Part 1.pdf|4 pages|sort
row PDF|Part 2.pdf|9 pages|sort
btn2 Add files
btn Combine
@F30|Crop pages|Stage 3|Artefact crop
top x|Crop|check
photo Drag the corners
chips This page*|All pages
@F31|Compress|Stage 3|viewer_export, pdf_compress
top back|Compress
row file|Statement.pdf|4.8 MB
opt Balanced*|Smallest|Under a size you choose|For upload limits
field Largest size allowed|2 MB
btn Compress
@F32|Export|Stage 3|viewer_export, Artefact
top back|Export
opt Pages as images*|Text|Word (beta)|Excel|PowerPoint|RTF
chips JPEG*|PNG
chips All pages|Current|Range
btn Export
@F33|Protect with password|Stage 3|pdf_lock, pdf_password_service
top back|Protect
field Password|••••••••
field Confirm|••••••••
row lock|Allow printing||on
btn Save protected copy
@F34|Remove password|Stage 3|pdf_password_service
top back|Statement.pdf
dialog Remove password
text A copy without a password is saved. The original stays.
btn2 Cancel
btn Save copy
@F35|Save a copy|Stage 3|viewer_file_actions
top back|Statement.pdf
sheet Save file
row folder|Save to app library|Organise in app folders
row share|Save to phone|Pick a folder on this phone
btn2 Cancel
@F36|Remove annotations|Stage 3|markup_sheets, _Picker
top back|Statement.pdf
dialog Remove annotations
row check|Highlight, page 1|Check this amount|on
row check|Sticky note, page 2|Call the bank|on
row check|Underline, page 4||off
btn2 Cancel
danger Remove
@F37|Working on a file|Stage 3|viewer_file_actions
top back|Statement.pdf
big file|Working|
prog 60|Page 7 of 12
btn2 Cancel
@F38|Saved|Stage 3|viewer_file_actions
top back|Statement.pdf
page Account statement
sheet Saved copy
row PDF|Statement_filled.pdf|App library · Bank
btn Open
btn2 Share
@F39|Print|Stage 3|pdf_print
top x|Print
page Account statement
row file|Printer|Save as PDF
btn Print
@F40|Mark up menu|Stage 3|markup_sheets
top back|Statement.pdf
sheet Mark up
row pen|Draw with a pen|
row file|Underline|
row file|Strike through|
row file|Sticky note|
row trash|Remove annotations|
@F41|Warning before a change|Stage 3|pdf_viewer_screen, tool_rules
top back|Signed.pdf
dialog Continue?
note The signature will show as changed or no longer valid.
text Other warnings here: XFA features are dropped; a file over 100 MB may crash the app.
btn2 Cancel
btn Continue
@F43|Before redacting|Stage 3|viewer_redact
top x|Redact
dialog Every page becomes a picture
text Text search and copy, links, bookmarks, attachments and form fields are lost.
btn2 Cancel
danger Redact
@F44|Import a certificate|Stage 3|my_signature_screen
top back|My certificate
dialog Certificate password
row key|signature.p12|Chosen file
field Password|••••••
btn2 Cancel
btn Import
@F45|Delete my certificate|Stage 3|my_signature_screen
top back|My certificate
dialog Remove this signature?
text Without its password it cannot be used again.
field Certificate password|
btn2 Cancel
danger Remove
@F46|Copies lose protection|Stage 3|pdf_viewer_screen, viewer_export
top back|Locked.pdf
dialog This copy will not be protected
text Printing or exporting makes a copy without the password or certificate lock.
btn2 Cancel
btn Continue
@F47|Discard typed boxes|Stage 3|viewer_tap_fill
top x|Fill
dialog Discard changes?
btn2 Keep editing
danger Discard
@F48|Compress could not help|Stage 3|viewer_export
top back|Compress
big warn|Could not get under 2 MB|The smallest is 2.6 MB
text Also: already under that size, or cannot be made noticeably smaller (only large colour photos).
btn Save the 2.6 MB copy
btn2 Close
@F49|Signature details|Stage 3|certificate_dialogs, Artefact
top back|Signed.pdf
sheet Signed by A. Rao
row warn|Signer not verified|Self-signed
row file|Signed|2 Jan 2027, 09:10
row key|Certificate ends|2 Jan 2029
row check|More added after signing|Also: could not be checked
btn Trust this signer
btn2 Close
@F50|Signature name taken|Stage 3|signature_pad_dialog
top back|Signature
dialog Name already used
text Choose another signature name.
btn OK
@F51|Tools this file cannot use|Stage 3|tool_rules
top back|Broken.pdf
sheet All tools
note Damaged or certificate-locked: other tools are hidden.
tools Share:share|Save:file|File info:file|Repair:gear
@F52|Insert pages|Stage 3|Artefact PagesScreen
top x|Organise pages
sheet Insert after page 2
row file|Blank page|
row folder|Pages from another file|
row cam|A new scan|
row copy|Copy this page as a picture|
@F53|Add a link|Stage 3|Artefact Edit
top x|Edit|check
page Agreement
dialog Add link
chips Web*|Page
field Address|https://example.com
btn2 Cancel
btn Add
@F54|Measure|Stage 3|Artefact QuickTools
top x|Measure|check
page Floor plan
mark 3.2 m
chips Distance*|Perimeter|Area
field Scale|1 cm = 1 m
@F55|Text to PDF|Stage 3|Artefact
top back|Text to PDF
field Title|Notes
field Text|Type or paste here
btn Create PDF
@F56|Save to app library|Stage 3|viewer_file_actions
top back|Statement.pdf
sheet Select destination folder
field File name|Statement_filled.pdf
opt No folder, top of the library|Bank*|Home
btn2 New folder
btn Save here
@F57|Save to phone|Stage 3|viewer_file_actions
top x|Save to phone|plus
field File name|Statement_filled.pdf
crumbs Internal storage|Download
row DIR|Invoices|4 items
row DIR|Tax|1 item
btn Save here
# Scan and create
@G01|Scan studio, empty|Stage 3|ImageToPdfStudioScreen
top back|Images to PDF
big cam|No pages added yet|
btn Scan document
btn2 Camera
btn2 Gallery
btn2 ID card
@G02|Add a page|Stage 3|studio_views
top back|Images to PDF
sheet Add page
row cam|Scan document|
row cam|Take photo with camera|
row IMG|Pick from gallery|
row file|ID card (front and back)|
@G03|Pages in the studio|Stage 3|studio_views
top back|Scan 2 Jan|gear,check
field Document name|Scan 2 Jan
thumbs Page 1*|Page 2|Page 3
dock plus:Add|grid:Crop|undo:Rotate|eye:OCR|star:Adjust|trash:Delete
@G04|Crop and edges|Stage 3|interactive_crop_view, document_edges
top x|Crop|check
photo Edges found. Drag to adjust
chips Auto-detect*|No crop
@G05|Filters and adjust|Stage 3|image_enhancement_service
top x|Adjust|check
photo Preview
chips Original|Auto-color*|Vintage|Light text|Crumpled
chips Warm|Cool|Grayscale|Whiteboard
slider Brightness|55|+10
slider Contrast|58|+15
row check|Apply to all pages||off
@G06|ID card, front|Stage 3|image_to_pdf_studio_screen
top back|ID card
big cam|Scan the front|Put the front of the card on a plain, dark surface
btn Scan
btn2 Cancel
@G07|Choose OCR pages|Stage 3|studio_convert
top back|Scan 2 Jan
dialog Recognise text on
opt Current page*|All pages|Page range
btn2 Cancel
btn Start OCR
@G08|OCR text|Stage 3|studio_ocr_sheet
top back|Scan 2 Jan
sheet Text, page 1 of 3
chips P1*|P2|P3|English ▾
field You can correct it|Recognised text appears here
btn Save OCR text
btn2 Copy
btn2 Share
btn2 Re-run page
@G09|Page and export settings|Stage 3|studio_convert
top back|Scan 2 Jan
sheet Page and export settings
chips A4*|Landscape|Letter|Fit
chips No margin|Standard*|Wide
chips Original|High*|Medium|Low
row file|Include OCR transcript page||off
row lock|Password protection||off
btn Create PDF
@G10|PDF created|Stage 3|studio_convert
top back|Done
big check|PDF created|Saved to app library, or the folder you picked
btn Open PDF
btn2 Share
btn2 Done
@G11|Discard the scan|Stage 3|image_to_pdf_studio_screen
top back|Scan 2 Jan
dialog Discard changes?
text 3 pages will be lost.
btn2 Keep editing
danger Discard and leave
@G12|ID card, back|Stage 3|image_to_pdf_studio_screen
top back|ID card
big cam|Scan the back|Both sides go on one A4 page, no margin
btn Scan
btn2 Cancel
@G13|Reorder scanned pages|Stage 3|studio_views
top back|Scan 2 Jan|check
row file|Page 1|Hold and drag|sort
row file|Page 2|Hold and drag|sort
row cam|Retake page 2|
toast Page 3 deleted|Undo
# Word, Excel and PowerPoint
@H01|Word viewer|Stage 4|WordViewerScreen
top back|Letter.docx|search,more
chips Print layout*|Reflow|100% ▾
page Dear Sir
dock pen:Edit|search:Zoom|file:Outline|share:Share
@H02|Word editor|Stage 4|WordEditorScreen, word_ribbon_toolbar
top x|Letter.docx|undo,check
chips Font ▾|12 ▾|Normal ▾|Spacing ▾
chips B|I|U|S|Color|Highlight|Clear
chips Left*|Center|Right|Justify|List|1.
page Dear Sir
dock plus:Table|file:Page break|sort:Divider
@H03|Word menu|Stage 4|word_viewer_screen
top back|Letter.docx|more
page Dear Sir
menu Save:check|Save copy:copy|Save to folder:folder|File info:file|Export to PDF:file|Share:share|Open externally:eye
@H04|Find and replace|Stage 4|word_viewer_screen
top back|Letter.docx
field Find|Sir
field Replace with|Madam
btn Replace
page Dear Sir
@H05|Outline and counts|Stage 4|word_viewer_screen
top back|Letter.docx
sheet Document outline
row file|1. Introduction|
row file|2. Request|
text Words 214 · Characters 1,180
@H06|Insert table|Stage 4|word_ribbon_toolbar
top x|Letter.docx
dialog Insert table
field Rows|3
field Columns|4
btn2 Cancel
btn Insert
@H07|Spreadsheet|Stage 4|ExcelViewerScreen, excel_grid_canvas
top back|Budget.xlsx|search,more
sheetgrid =SUM(C2:C4)
text Count 3 · Sum 1270 · Average 423 · Min 150 · Max 900
chips Sheet1*|Sheet2|+
slider Zoom 40 to 250%|30|100%
@H08|Cell formatting|Stage 4|excel_ribbon_toolbar
top x|Budget.xlsx|undo,check
sheetgrid 220
sheet Format
chips 11 pt ▾|B|I|U|Text|Fill
chips Left|Center|Right|Wrap|Merge
chips Currency|Percent|Number|+.0|-.0
chips All borders|Outer|Bottom|None
@H09|Rows, columns, sort|Stage 4|excel_ribbon_toolbar
top x|Budget.xlsx
sheetgrid 4
menu Insert row above:plus|Insert row below:plus|Delete row:trash|Insert column left:plus|Insert column right:plus|Delete column:trash|Sort A to Z:sort|Sort Z to A:sort
@H10|Functions|Stage 4|excel_formula_bar
top x|Budget.xlsx
sheet Insert function
chips SUM|AVERAGE|COUNT|COUNTA
chips MIN|MAX|IF|IFERROR
chips VLOOKUP|CONCAT|ROUND|TODAY
field Go to cell|B12
@H11|Sheet actions|Stage 4|excel_viewer_screen
top back|Budget.xlsx
sheet Sheet1
row pen|Rename sheet|
row copy|Duplicate sheet|
row trash|Delete sheet|
row share|Export sheet as CSV|
@H12|Unsaved changes|Stage 4|excel_viewer_screen, word_viewer_screen
top back|Budget.xlsx
dialog Unsaved changes
btn Save (overwrite)
btn2 Save copy
danger Discard
@H13|Office file error|Stage 4|excel_viewer_screen, office_open_router
top back|Old.xls
big warn|This file could not be opened|
btn Open with another app
@H14|Slides viewer|Stage 4|Artefact slides
top back|Talk.pptx|play,more
thumbs Slide 1*|Slide 2|Slide 3|Slide 4
btn Present
@H15|Present|Stage 4|Artefact PresentMode
gap
photo Slide 2 of 14
gap
dock back|play|x
@H16|Export to PDF|Stage 4|word_to_pdf_service
top back|Export
big file|Exporting to PDF|
prog 55|Rendering
@H17|Text style|Stage 4|word_ribbon_toolbar
top x|Letter.docx
sheet Style
opt Normal*|Title|Subtitle|Heading 1|Heading 2|Heading 3
chips Font 1 of 6 ▾|Size 8 to 72 ▾|Line spacing ▾
@H18|Spreadsheet menu|Stage 4|excel_viewer_screen
top back|Budget.xlsx|more
sheetgrid 220
menu Save:check|Save copy:copy|Save to folder:folder|File info:file|Export CSV:file|Share:share|Open externally:eye
@H19|Selecting cells|Stage 4|excel_grid_canvas
top x|Budget.xlsx
sheetgrid B2:C4
text Hold or drag a handle for a range. Tap a header or the corner for a row, column or all. Drag a header edge to resize.
text Count 6 · Sum 1086
@H20|Too big to edit|Stage 4|office_open_router
top back|Large.xlsx
big warn|Over 25 MB|It opens in another app
btn Open with another app
@H21|More for office files|Stage 4|Artefact SheetViewer
top back|Budget.xlsx
sheet More
row file|Save as another format|
row grid|Chart from selection|
row pen|Speaker notes|For presentations
# Notes, voice, photos, QR and widgets
@I01|Notes and lists|Stage 5|Artefact notes
top back||plus
h Notes
chips All*|Notes|To-do|Voice
chips Folders ▾|Pinned|Locked|Photo notes
row folder|Work notes|4 notes
row lock|Private note|Locked
cards Paper:Thought:2 Jan|Sage:Shopping:3 of 5|Butter:Meeting:Yesterday|Lavender:Voice memo:0:42
@I02|Note editor|Stage 5|Artefact NoteEditor
top back|Meeting|share,check
page Agenda
dock pen:Format|IMG:Picture|mic:Voice|check:List
@I03|To-do and shopping list|Stage 5|Artefact todo
top back|Shopping|more
row check|Vegetables||on
row check|Fruit||on
row check|Milk||off
field Add item|
btn2 Clear ticked
btn2 Archive list
@I04|Quick to-do tile|Stage 5|Artefact QuickTodo
gap
sheet Quick to-do
field Task|Pay the electricity bill
btn Add
@I05|Record voice|Stage 5|Artefact VoiceRecorder
top x|Recording
wave 0:23
btn Stop and save
@I06|Play voice|Stage 5|Artefact DeskAudio
top back|Voice memo|share
wave 0:12 of 0:42
btn Play
btn2 Repeat
btn2 Import audio
@I07|Mind map|Stage 5|Artefact MindMap
top back|Mind map|share,check
chips Map*|Outline|Layout ▾|OPML
search Find an idea
nodes Trip plan|Tickets|Hotel|Packing|Budget|Places
dock plus:Node|pen:Edit|trash:Delete
@I08|Photo editor|Stage 5|Artefact PhotoEditor
top x|Photo|undo,check
photo Photo
chips Crop*|Light|Colour|Markup
chips Blur|Pixelate|Text|Mirror
field Straighten|2°
@I09|Scan a QR code|Stage 5|Artefact QrScanner
top x|Scan QR
photo Point at a code
btn2 Pick from gallery
@I10|Scanned link|Stage 5|Artefact ScannedWebLink
top x|Scan QR
sheet Web link
text https://example.com/page
btn Open
btn2 Copy
@I11|Make a QR code|Stage 5|Artefact QrEditor
top back|New QR
chips Link*|Text|Wi-Fi|Contact
chips Email|SMS|Location|Event
chips Colours|Logo|Frame|Size
field Link|https://example.com
code Preview
btn Save
@I12|My QR codes|Stage 5|Artefact QrLibrary
top back|QR codes|plus
row qr|Office Wi-Fi|Wi-Fi|share
row qr|Portfolio|Link|share
btn2 Print as PDF
@I13|Saved links|Stage 5|Artefact SavedLinks
top back|Saved links
row share|example.com/guide|Saved 2 Jan|more
@I14|Home-screen widgets|Stage 5|Artefact widget
gap
text Choose widgets: Recent, Starred, Note, To-do, Voice, Scan
cards Paper:Recent:3 files|Sage:Shopping:Milk|Lavender:Voice:Record|Peach:Scan:New
gap
@I15|Language|Stage 5|Artefact strings
top back|Language
opt System*|English|Hindi|Telugu|Arabic|German|Spanish|French|Italian|Portuguese (Brazil)|Portuguese (Portugal)|Russian|Chinese|Turkish|Vietnamese
@I16|Note folders|Stage 5|Artefact DeskFolders
top back|Folders|plus
row folder|Notes|12
row folder|Pictures|4
row folder|Mind maps|2
row folder|Files|9
@I17|My QR, batch and history|Stage 5|Artefact QrOrganizer, MyQrSheet
top back|QR tools
row qr|My QR code|Contact card
row file|Make many from a CSV|
row undo|Scan history|
row file|Put a code into a PDF|
# Settings, updates and developer
@J01|Settings|Stage 2|approved settings
h Settings
search Search settings
ok Protected by fingerprint and PIN
row eye|Appearance|Theme, colour, text, glass, language|›
row home|Start screen|Home|›
row folder|Save files to|Download/PaperVault|›
row file|Reading and opening files||›
row lock|Lock and privacy|Fingerprint, 5 minutes|›
row key|Saved passwords||›
row pen|Signatures||›
row cloud|Backup and restore||›
row gear|Developer tools|Shown once unlocked|›
row file|About|Version 2.0 (Dev) ●|›
dock home:Home|folder:Library|key:Passwords|gear:Settings*
@J02|Settings search|Stage 2|settings_pages
top back|Settings
search lock
row lock|Auto-lock timeout|Security
row lock|Hide from screenshots|Security
@J03|Appearance|Stage 2|settings_pages
top back|Appearance
chips System*|Light|Dark
sec Accent colour
swatch
btn2 More colours
slider Text size, Smaller to Default|43|-4
row PDF|Sample: Bank statement.pdf|240 KB
row eye|Glass and motion||›
row file|Language|System|›
@J04|Pick a colour|Stage 2|ColorPickerDialog
top back|Appearance
dialog Choose colour
swatch
field HEX|#0A84FF
btn2 Cancel
btn Apply
@J05|Glass and motion|Stage 2|Artefact GlassMotionSettings
top back|Glass and motion
chips Default*|Frosted|Crystal|Clean
field Frost|50%
field Motion|Calm
row star|Haptics||on
@J06|Start screen|Stage 2|settings_pages
top back|Start screen
opt Home*|My Library|On Phone
@J24|Opening files|Stage 2|Artefact PreferredApps
top back|Opening files
row eye|Quick Preview|A card over the other app|on
row share|Preferred apps|For the Open button
sec Preferred apps
row check|PaperVault||on
row check|WPS Office||off
row check|Drive PDF Viewer||off
@J07|Lock and privacy|Stage 2|approved settings
top back|Lock and privacy
sec Unlock with
row finger|Fingerprint or face|A scan is needed to turn on|on
row key|PIN|Set|Change
row trash|Remove PIN||›
sec Lock after
seg 3 min|5 min|10 min*|15 min|30 min
btn2 Another time
sec Privacy
row eye|Hide from screenshots|Also hides the recent apps preview|on
row key|Security question|Asked before showing passwords|›
@J25|Save files to|Stage 2|approved settings
top back|Save files to
row folder|Download/PaperVault|Where new copies are saved
btn Choose another folder
@J26|Signatures|Stage 3|approved settings
top back|Signatures
sec Digital signature
row key|My certificate|Valid until 2029|›
sec Drawn signatures
row pen|Signature 1||more
row pen|Initials||more
btn Add signature
@J27|Developer mode, taps left|Stage 2|approved developer-unlock
top back|About
big lock|PaperVault|Version 2.0
toast 2 taps to unlock developer mode|
@J08|Auto-lock time|Stage 2|settings_pages
top back|Lock and privacy
sheet Auto-lock timeout
slider 3 to 30 minutes|26|10 minutes
btn Done
@J09|Confirm to remove PIN|Stage 2|settings_screen
top back|Lock and privacy
dialog Remove PIN
text Use your fingerprint, or enter the current PIN.
field Current PIN|
btn2 Cancel
danger Remove
@J10|About|Stage 2|approved settings
top back|About
big lock|PaperVault|Version 2.0, tap 5 times for developer mode
row undo|Check for updates||›
row play|Check on startup||on
row file|Open-source licences||›
text Your data is encrypted and stays on this phone unless you share it or back it up.
@J11|Licences|Stage 2|new (required by reused code)
top back|Licences
row file|Artefact|MIT or Apache-2.0
row file|Plus Jakarta Sans|OFL-1.1
row file|AndroidLiquidGlass|Apache-2.0
@J12|Update available|Stage 2|UpdateAvailableDialog
top |Home
dialog Update available
text What's new: faster search, fixes
btn Download and install
btn2 Later
@J13|Downloading update|Stage 2|UpdateProgressDialog
top |Home
dialog Downloading
prog 64|18 of 28 MB
btn2 Cancel
@J14|Update failed|Stage 2|update_dialogs
top |Home
dialog Install failed
note Download failed. Check the connection.
btn2 Close
btn Try again
@J15|Enable developer mode|Stage 2|approved developer-unlock
top back|About
dialog Enable developer mode
text Enter developer password to unlock developer tools.
field Password|••••••
btn2 Cancel
btn Unlock
@J16|Developer tools|Stage 2|approved settings
top back|Developer tools
seg Logs*|Database
chips All*|Info|Warnings|Errors
row file|App started|09:14:02
row warn|Backup folder missing|09:14:05
row x|Could not read a file|09:15:40
btn2 Export logs
row key|Encryption key||›
row file|Export queue||›
row gear|Log settings||›
row trash|Clear logs||›
@J17|Encryption key|Stage 2|developer_screen
top back|Developer tools
dialog Encryption key
text Key present: yes. Fingerprint (first 8 bytes): 3fa9c1d2
btn Close
@J18|Logs|Stage 2|DebugLogsScreen
top back|Debug logs|copy,trash
search Search logs
row file|INFO Settings loaded|09:41
row warn|ERROR Sync failed|09:12
btn Save logs
@J19|Database tables|Stage 2|developer_screen
top back|Database|share
chips recents*|logs|exports
row file|Record 1|Statement March.pdf|pen
row file|Record 2|Letter.docx|pen
chips Previous|Page 1|Next
@J20|Edit or delete a record|Stage 2|developer_screen
top back|Database
dialog Edit record (ID 1)
field file_name|Statement.pdf
btn Update
danger Delete record
@J21|Export database|Stage 2|developer_export
top back|Database
dialog Export database
opt All records*|Limit records
btn2 Cancel
btn Export
@J22|Installing update|Stage 2|InvocationDialog
top |Home
dialog Installing
prog 100|Installing...
text The app may close to finish. Open it again in a moment.
@J23|Already up to date|Stage 2|settings_screen
top back|About
dialog You are up to date
text This is the latest version.
btn OK
@J28|Settings, no lock set|Stage 2|settings_pages
h Settings
note No app lock set
row lock|Lock and privacy|Set one up|›
@J29|Update you must install|Stage 2|update_dialogs
top |Home
dialog Update required
text This version can no longer be used.
btn Download and install
@J30|Wrong developer password|Stage 2|approved developer-unlock
top back|About
dialog Enable developer mode
field Password|••••••
note Incorrect password
btn2 Cancel
btn Unlock
@J31|Log settings|Stage 2|developer_screen
top back|Developer tools
dialog Log settings
slider Keep 50 to 5000 entries|6|300
chips Tag ▾|Newest first
btn2 Cancel
btn Save
@J32|Reading and opening files|Stage 2|Artefact SettingsScreen
top back|Reading and files
row eye|Keep screen on||off
row eye|Always night mode||off
row file|Keep copies of opened files||on
row eye|Reduce transparency||off
row share|Opening files|Quick Preview, preferred apps|›
row share|Export everything as ZIP||›
@J33|Confirm before changing the question|Stage 2|passwordpdf issue 7
top back|Lock and privacy
sheet Confirm it is you
big finger|Use your fingerprint or phone PIN|Needed to change or reset the security question
btn2 Cancel
# Feedback and states
@M01|Message after an action|Stage 2|Artefact GlassToast
top back|My Library
row PDF|Statement March.pdf|240 KB|more
gap
toast Saved to app library|Open
@M02|Undo after removing|Stage 2|Artefact GlassToast
top back|My Library
row PDF|Statement April.pdf|251 KB|more
gap
toast Moved to Recently deleted|Undo
@M03|Loading a list|Stage 2|new
top back|My Library
search Search my library
skeleton 6
@M04|Refreshing folders|Stage 2|document_dashboard_screen
top back|My Library
prog 45|Syncing...
row DIR|Downloads (synced)|42 items|more
toast Sync completed|
@M05|Nothing matches|Stage 2|dashboard_list
top back|My Library
search zzz
chips PDF*|This week
big search|No files match these filters|
btn2 Clear filters
@M06|Password copied|Stage 2|PasswordManagerScreen
top back|Passwords
row key|Bank statement|tags: Banking|copy
gap
toast Password copied to clipboard|
@M07|Could not save|Stage 2|new
top back|Statement.pdf
note Not enough space to save the copy
page Account statement
btn Try again
@M08|Notifications|Stage 2|export_queue_service, main
gap
notif Exporting Bank.zip|12 of 40 files|30
notif Export finished|Bank.zip · tap to open the folder
notif Export failed|Tax.zip · tap to see why
notif File already exists|Invoice.pdf is in 2 places · tap to choose
gap
# Ideas from PDFChef
@K01|Compare two PDFs|Parked|PDFChef
top back|Compare
row PDF|Contract v1.pdf|
row PDF|Contract v2.pdf|
note 14 words changed on 2 pages
btn Show differences
@K02|Clean hidden information|Parked|PDFChef
top back|Clean up
row file|Author and dates||on
row file|Comments||on
row file|Attachments||off
row file|Scripts||on
btn Save clean copy
@K03|Remove blank pages|Undecided|PDFChef
top back|Blank pages
thumbs 2*|7*|9*
btn Remove 3 pages
@K04|Document info|Undecided|PDFChef
top back|Document info
field Title|Annual report
field Author|
field Keywords|
btn Save copy
@K05|Header and footer|Undecided|PDFChef
top back|Header and footer
field Header|Confidential
field Footer|Page {n} of {total}
page Preview
btn Apply
@K06|Make fillable|Undecided|PDFChef
top x|Make fillable|check
page Form
mark New text field
dock pen*:Text|check:Box|file:Date
@K07|Extract images|Parked|PDFChef
top back|Images
files IMG:1|IMG:2|IMG:3|IMG:4
btn Save all
@K08|Batch processing|Parked|PDFChef
top back|Batch
opt Compress*|Protect|Watermark|Rotate
row PDF|8 files chosen|
btn Run
@K09|Invoice, receipt, quote|Undecided|PDFChef
top back|Create
chips Invoice*|Receipt|Quote
field Bill to|
field Item|
field Amount|
btn Create PDF
# Local AI (switched off today, parked)
@L01|AI studio|Parked|AiStudioScreen
top back|AI (beta)|gear
page What does my statement say?
field Ask|
btn Send
@L02|Manage AI models|Parked|AiModelManagementDialog
top back|AI
sheet Manage AI models
row file|Small model|1.1 GB|Get
row file|Larger model|2.4 GB|Get
@L03|Approve a model download|Parked|AiModelApprovalDialog
top back|AI
dialog Download model?
text 1.1 GB will be downloaded.
btn2 Cancel
btn Download
@L04|Pick a library PDF|Parked|AppLibraryPdfPicker
top back|AI
sheet From app library
row PDF|Statement.pdf||check
row PDF|Guide.pdf|
btn Use
@L05|AI diagnostics|Parked|AiDiagnosticsScreen, _ChunksInspectorSheet
top back|AI diagnostics|share
row file|Query tokens|
row file|Indexed chunks|128
row file|Model prompts|
@L06|Prompt management|Parked|AiPromptManagementScreen
top back|Prompts
row pen|Master system prompt|Version 3
row undo|Version 2|Roll back
btn Edit instructions
@L07|Rename or delete a chat|Parked|AiStudioScreen
top back|Chat history
row file|Bank questions|2 Jan|more
menu Rename Chat:pen|Delete Chat:trash
@L08|Protected PDF in AI|Parked|AiStudioScreen
top back|AI
dialog Protected PDF detected
text Grant permission to try your saved passwords?
field Password|
btn2 Cancel
btn Unlock
@L09|Indexed documents and models|Parked|AiDiagnosticsScreen
top back|AI diagnostics
chips Documents*|Chunks|Vectors|Models
row PDF|Statement.pdf|14 chunks|more
row PDF|Guide.pdf|62 chunks|more
@L10|Export diagnostics|Parked|AiDiagnosticsScreen
top back|AI diagnostics
dialog Export diagnostics
opt PDF document*|Excel spreadsheet|Word document
btn2 Cancel
btn Export
@L11|Reset, roll back or delete a prompt|Parked|AiPromptManagementScreen
top back|Prompts
dialog Reset to factory default?
text A new version is made from the original.
btn2 Cancel
danger Reset
`;
