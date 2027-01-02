# Backups and restore

A user installing PaperVault beside PDF Manager can bring their saved passwords, library
and settings using exported files. The library holds references. A document in the old
app's private storage appears as missing until the user imports the file separately.
The user's January 2 choice of the papervault-app Google Cloud project isolates the two Drive folders. PaperVault
lists only its own backups. Old drawn signatures exist only in the old Drive folder.
A separately exported certificate belongs to the signature import flow in track 08.

## Data and trust

[Format notes](../../BACKUP-FORMATS.md) and the Flutter services define the wire format.
PWDBAK holds passwords and DOCSETV1 holds documents, recents and settings. Both use JSON, Argon2id and AES-256-GCM. The envelope counts and date
are hints. Only authenticated payloads determine the review and writes. PPDFCLOUD
authenticates the exact header including its newline and contains optional whole files
and signature data. Check bounds before deriving a key, limit concurrent derivations
and keep passphrases and clear data in memory. A failed local or outer Drive open leaves stores untouched. A failed inner part affects only that part.
A new password file needs a nonblank phrase, documents need eight characters and Drive
needs twelve. Length uses UTF-16 units as in Dart. Flutter rejects whitespace-only password exports.
Opening accepts any length. Local counts and dates may change without affecting decryption.
Limit reads to 32 MiB and reject excessive key costs before deriving. A maximum 256 MiB
derivation may exceed a small phone's heap. Report insufficient memory and avoid parallel
derivations. Process inner files one at a time.

## Restore

Ask IdentityGate before revealing passwords or accessing Drive. The gate must allow
access before reading any local secret. Compare name first, then secret. Skip identical
rows, import new ones and suffix a taken name with a different secret even if the
secret matches another row. For a known secret under a new name offer skip, import
or rename. Preserve tags, favourites and dates. Allocate the first free suffix and retry PasswordVault.import on NameTaken. Report actual successful writes and stop on an unavailable key.

Match files by path and folders by path or case-insensitive name within a matched parent.
Add missing rows by default. Choosing a child includes its ancestors. Choosing a folder
includes descendants. A synced folder follows a phone folder and must be selected as a unit. Keep existing entries when
merging. Replace requires confirmation of the exact removals. Reject replacement if
records are unreadable or the library changed during review. Undo restores the library
snapshot only while the post-restore library still matches. Settings are opt-in.
Keep newer recents and skip paths absent from both the library and the phone.

Drive uses the drive.appdata OAuth scope and appDataFolder space. Group by device using the name's device ID.
List newest first by UTC timestamp. Never delete unknown devices. Explicit deletion may include other phones. Upload a
new file, download by its returned ID and compare bytes before pruning beyond the
newest three from this device. Keep the verified upload even if the clock moved back. Delete selected files only after explicit confirmation.
Disconnect clears local authorisation. Restore selected parts independently and report
each outcome. Keep the .p12 password protection and use SignatureStore for drawn PNGs.

## Alternatives and boundaries

A shared Google Cloud project would allow automatic migration from the old Drive folder.
The separate project isolates access and requires local export. Verify migration with
Flutter-generated files and test live Drive with PaperVault's own account data.
core-backup provides BackupCodec, payloads, restore planning and Drive policy.
feature-backup supplies backupGraph, Android authorisation, storage and screens.

## Detailed Implementation Plan

1. Copy the Flutter sources to E: and generate synthetic fixtures with the original
   services. Test all formats, wrong secrets, changed ciphertext, header tampering,
   hostile costs and short restore phrases. Read Kotlin output in Flutter.
2. In core-backup add the catalog's Bouncy Castle and JSON dependencies. Implement
   BackupCodec in BackupFiles.kt using the lightweight Argon2 generator and JCA GCM.
   Separate local envelope parsing from binary header parsing. Validate lengths,
   types, format and magic before work. Use fresh random salts and nonces.
3. In Payloads.kt map Flutter JSON to core-model rows and back. Use local time for
   unzoned dates, Long for ARGB and comma-separated password tags. Include sourcePath and filePath and derive fileIds from child parentId values. Preserve encryptedTags as opaque data.
   Restore.kt plans conflicts and library changes, with tests for duplicate names,
   missing files, nested folders, replacement, stale review and undo. Use toBackupMap and
   applyBackupMap. Remap colliding IDs and parent IDs. Compare LibraryStore.all() against
   the reviewed snapshot before replaceAll and the committed snapshot before undo. The
   current store has no conditional swap. Concurrent edits between these calls remain a
   risk until track 06 supplies an atomic compare-and-replace contract. Test stale
   snapshots and document the race. Undo covers library rows only, never phone files.
4. DriveBackups.kt owns name parsing, retention and verification behind a small
   transport contract. Test with an in-memory transport. In feature-backup implement
   DriveClient.kt with Google authorisation, HTTPS REST, paging and bounded downloads.
   Use play-services-auth AuthorizationClient and INTERNET. Use the app's one-pause
   exemption for consent, file selection and sharing. Cancel leaves the user at review.
   After process death start over. Persist a random device ID in private settings.
   Require both own signature files for setOwn, report incomplete pairs. Skip identical
   PNGs and suffix colliding names and IDs. Report failed writes per part.
5. Replace BackupGraph.kt's placeholder. Use the shared design and navigation,
   a screen state holder and AppServices. A03 offers file, Drive and fresh start.
   D01–D06 cover export and picking, D07–D08 password conflicts, D09–D11 and D20
   library review and undo. D12–D19 and D21–D23 cover connection, signatures,
   progress, part selection, summary, deletion, errors, consent and disconnect.
   Keep secrets out of routes, saved state and logs. Use jobs for long operations.
6. Run unit tests, lint and debug build. Compare the 24 screens on emulator-5602
   in both themes with approved drawings. Test a PaperVault Drive round trip with
   a test account. Review with EGM before opening the pull request.

The foundation supplies contracts and an entry point. Track 03 currently denies identity
requests. Tracks 04 and 06 supply in-memory stores until their implementations land.
Use fakes for isolated tests and report live integration gaps. The welcome flow needs
a route to A03 from its owner. Track 05 currently lacks usable storage. Use the system picker for local access and
check actual paths for missing files. Use the original services under passwordpdf/lib
and the screen map in [track 01](../01-backup.md) and [drawings](../../design/approved/).

## Files and checks

Under core-backup and feature-backup update build.gradle.kts. Add Kotlin sources under
src/main/kotlin/com/worloncode/papervault/core/backup and the corresponding feature/backup
package. Add BackupFiles, Payloads, Restore and DriveBackups and their tests in the
matching src/test tree. Store synthetic files in core-backup/src/test/resources.
Run :core-backup:test after each step. Add the feature manifest, DriveClient,
BackupGraph, BackupState and BackupScreens. Verify with :feature-backup:lintDebug
and :app:assembleDebug. Test live Drive after identity is available. Only these two
modules and this design change.
