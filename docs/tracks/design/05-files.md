# Track 05 · Files and pickers

## Goal

People need to find and choose files from phone storage and an SD card, then copy, move,
rename, archive or remove them. Other screens need the same picker and a safe way to
save their output. Files changes phone storage. My Library changes its catalogue.
The [track](../05-files.md) defines N01–N36. Use the [approved drawing](../../design/approved/n-files.png) and
passwordpdf/lib/features/documents/screens/file_system_browser.dart for layout and behaviour. [Shared UI](00-foundation.md)
supplies the rows, sheets and navigation. Keep changes inside feature-files.

## Boundaries and decisions

FilesModule supplies FileStore and SaveService to AppServices. FilesGraph answers
PickFiles with an ArrayList of absolute paths and PickFolder with one absolute path.
Back at the root returns null. The existing PickSaveTarget screen supplies the name
and destination. A phone save returns the committed path. A library save stores a
private copy and publishes a LibraryItem under the chosen folder. LibraryStore owns
that catalogue. Track 06 owns the OnPhone library view. PDF and office operations use the core-model
interfaces or the owning screen's route. Use existing dependencies only.

The system picker would give access only to granted locations and would change the
approved flow. Use the app browser and Android's storage settings. On API 30 and
later check all-files access. On API 29 use the legacy storage permissions. Recheck
on return. Show N29 for missing permission and N31 for inaccessible locations.
Use mounted storage roots, reject paths outside them, hidden app data and symbolic
links, and keep private output and recycle storage out of the listing. A vanished
volume or a denied folder is an error, distinct from an empty folder.

Use a folder listing for navigation, and MediaStore for Recent and Documents.
This avoids scanning the entire phone on every tap, at the cost of indexing lag.
Recent shows the 100 most recently modified files. Show folders first, sort by name, date or size with a
stable path tie-breaker, and reverse the same sort on a second tap. Persist sort and
grid/list settings. Search is case-insensitive. Filter each row by its own name and modification date. Over 10 MB hides folders.
Type and extension restrictions leave folders visible. Search only the current list. Single
selection replaces the previous file. Multi-selection keeps the order of selection
across folders. Recheck every path before answering. No picker changes files.

## File safety

Stage output alongside its destination. Writing directly to the final name risks
truncating an existing file on failure. Copy in bounded chunks, check cancellation
between chunks and before publication, close streams and compare source and staged bytes. Recheck size, modification time
and file key when available before publish, removal and undo. If the source or
destination changed, stop and preserve both versions. Reject
self-copies, descendant targets, overlapping selections and unsafe names. Keep both
chooses a free suffix before the extension. Skip leaves both sides untouched. Replace
requires explicit confirmation and preserves the previous destination until the new
one is ready. A failed transfer cleans up only its own staged data. Each completed
item is reported separately. Stop leaves completed copies and all unfinished sources.

A same-volume move uses a rename. For a cross-volume move, confirm the source
removal before starting. Declining leaves both locations untouched. Publish a
verified copy before removing the source. Cancellation before removal leaves both
copies. A failed removal reports both locations and offers no destructive Undo.
Undo checks the moved entry and the original name before moving it back. Recycle
uses a unique location on the same volume and records the original path and date.
Restore uses the same collision rules. Confirm permanent deletion and emptying the
bin in the app. N35 automatically removes expired entries without a second confirmation. Count 30 days
from the completed move, independent of file dates and wall-clock changes. Store the
boot count, monotonic elapsed time and accrued age in the private record. On each
store startup, bin refresh and remount add elapsedRealtime differences only within
the same boot. On reboot preserve the last accrued age and start a new interval.
Unobserved time across boots can delay expiry. Missing or inconsistent timing data
must never cause early removal. Test old timestamps, a forward clock jump, restart
and the exact expiry boundary with synthetic files.
A missing volume keeps its entries until it returns. Before recycling, write a
private pending record with the original path, volume, date and unique bin path.
A restart or remount reconciles the record against the actual locations. For
replacement keep the old item under a unique sibling name and record the swap
before renaming. Roll back a failed publication. A later recovery must preserve
both versions when the outcome is ambiguous.

For a library destination, use SaveService and retain phone originals. A move into
My Library requires an explicit choice to recycle the original after a successful
save. Undo restores the recycled source only when its old name is free. Keep the
library copy if restoring the source fails. For extraction into My Library, stage
the complete tree privately, then publish the folder and entries together.

ZIP creation and extraction use the platform ZIP streams. Validate names, reject
absolute paths, traversal, duplicate targets and unsafe links. Count expanded bytes
as they are written, check available space and enforce 10,000 entries and 1 GiB expanded bytes.
Publish a staged directory only after the complete archive passes. Extract into a new folder named after the archive. Keep both chooses a free name,
Skip leaves the old tree, and Replace uses the recorded swap. A bad archive,
cancellation or missing space must leave the destination untouched.

## Detailed Implementation Plan

Use feature-files/src/main/kotlin/com/worloncode/papervault/feature/files for Kotlin
files below, and the same package under feature-files/src/test/kotlin for tests.
Modify this design, FilesGraph.kt, FilesModule.kt and feature-files/src/main/res/values/strings.xml.
Create feature-files/src/main/AndroidManifest.xml and feature-files/src/main/res/xml/file_paths.xml.
Create all other named Kotlin files and tests. Use the existing AndroidX APIs from core-ui.
Declare MANAGE_EXTERNAL_STORAGE and legacy read/write permissions through API 29.
Use a non-exported FileProvider with authority ${applicationId}.files and a temporary
read grant for the selected file only. Map the primary external volume and the private
library output directory. Use the same pause exemption for the storage settings intent.

1. Write BrowserTest.kt for extension, selection, search, order and filter rules.
   Browser.kt holds folder, tab, query, selection and sort state. FilesGraph.kt
   replaces the placeholders for Route.Files, Route.PickFiles and Route.PickFolder.
   BrowserScreen.kt uses Page, FileRow, LeadTile, SearchField, Crumbs, Chip,
   VaultField, VaultSheet and shared loading/error states. Use the caller's action
   string. An empty ext argument allows every file. Normalize extensions by
   removing leading dots and lowercasing. many=false permits one path, including
   Merge (N28) and the first PDF choice (N36). many=true supports N26. N26–N28 and N36 use the same state as N01–N12 and N29–N33. Show the
   permission request only on entry to a browser and resume the requested folder.
   Verify the picker with the real store in step 2 before its pull request.
2. Test DeviceFiles.kt in DeviceFilesTest.kt using only isolated synthetic files.
   FilesModule.kt constructs the store with the mounted roots and private files
   directory. Validate paths on read and write. Use core-model isValidFileName
   and keepExtension. Read listings off the UI thread. Use Files.readAttributes
   without following links. entry returns null for a missing path. A denied listing
   throws, and an empty folder returns an empty list. openWrite is a direct stream
   for a new file. FileSaver stages separately and commits only after a successful
   callback. Use filesDir/library/<item id>/<name> for private copies. Match same
   name and parent for Replace, keeping the path and ID. Roll back the old bytes
   and catalogue on failed publication. Implement SaveService in
   FileSaver.kt, with FileSaverTest.kt checking phone and library targets, failures,
   replace, skip and collision names. Verify :feature-files:testDebugUnitTest and
   :feature-files:compileDebugKotlin. Ship the picker, FileStore and saver together.
   Test both registered picker routes with real files on emulator-5610.
   Record a private save's pending path and library ID before publication. On
   restart check LibraryStore for that ID. Preserve unlisted copies for recovery.
3. Add Transfers.kt and TransfersTest.kt for file and tree copies, cross-volume
   moves, rename, recycle, restore and failure during each commit. Use a per-store
   mutation lock, per-item temporary siblings, and a private properties file per
   recycle UUID under filesDir/recycle. Store the source, bin path, timestamp and
   volume. Return the unique bin path as the recycled FileEntry.path and use it
   for restore. A missing volume defers recovery. If only the original exists,
   discard the pending record. If the bin exists retain the record. If both exist
   keep both and require a new conflict choice.
   Recheck paths after conflict resolution. Test cancellation after the first buffer
   and after the first completed item. Add Archive.kt and ArchiveTest.kt for ZIP
   round trips, corrupted entries, maximum 10,000 entries and 1 GiB total expanded
   bytes, and cancellation. Accept the limits and reject the next byte or entry.
   Use 64 KiB stream buffers. Run the unit suite again.
4. FileActions.kt and FileDialogs.kt implement N13–N25, N34 and N35. Use JobRunner
   for transfers that continue in the background. Track bytes and committed paths
   in the transfer session keyed by job ID. Resolve conflicts before backgrounding.
   Retain the session while work is active. Undo covers only completed moves.
   Disable Share and hide phone deletion from library actions when folders are selected.
   Reuse FileOptionsSheet for N14 and Messages for N34. Show item and byte progress,
   Stop, conflicts and Undo. Use the selected phone folder or a library destination.
   For external opening and sharing, grant a read-only content URI through the
   feature provider. Call AppLock.exemptNextPause before launching the intent.
   This forgives one pause for 30 seconds. Use the shared routes for PDF and
   office files. Expose controls only where their action is available. Confirm
   permanent removal and replacement with the actual names and counts.
5. Build on E: after checking for 4 GB free. Use emulator-5610 with made-up files
   only. Check light and dark against the approved drawings, including empty and
   blocked directories, confirmation, cancellation and undo. Review the result
   with EGM, run test, lintDebug and assembleDebug, and open a PR to dev-initial.
   Record any outstanding work or checks as labelled GitHub issues.
