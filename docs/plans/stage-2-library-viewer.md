# Stage 2: lock, passwords, library, viewer, settings

**Screens:** section N (file manager), A (except A03), B (except B40), C, E01 to E05, E07 to E09, E11, E12, J.

## Before the screens

Prove the Rust engine (see `../PLAN.md`): arm64 build, APK size, render a page, open a
password file. The viewer depends on it.

## Features

- **Lock:** opening, welcome, fingerprint, 4-digit PIN, security question, auto-lock, hide from
  screenshots, permission to read files, leave-app question, what's new.
- **Home and navigation:** home cards, create menu, bottom navigation, launcher shortcuts,
  start screen choice.
- **Library:** grid and list, folders, synced device folders, import with conflict handling,
  move, rename, favourites, sort, filter, search, choose many, delete (two steps), removed and
  recently deleted, file information, copies, export as ZIP with progress, share, incoming
  files, On Phone browser.
- **File manager (N01 to N35):** our own browser of all phone storage and SD card: Folder,
  Recent and Documents tabs, grid and list, filters, sort, hidden files, choosing many, pickers
  for import, folder and merge. New over the old app: copy, move, rename, new folder, ZIP and
  extract, recycle bin. Needs "All files access"; Android keeps `Android/data` closed even then,
  and Google Play restricts this permission if we ever publish there.
- **Passwords:** list, add, tags, favourites, history, rename, delete, search; saved passwords
  tried when a locked file opens.
- **Viewer:** pages, find, go to page, thumbnails and bookmarks, links, saved place, reading
  mode, read aloud, tabs, Quick Preview over other apps.
- **Opening files:** tap opens; hold or ⋮ gives options with Open with, Share and Print; several
  chosen files open as tabs or are shared. Screens B09 to B14, B43 to B51, J24; behaviour and
  timing in [design/MOTION.md](../design/MOTION.md).
- **Settings:** appearance, accent colour, text size, glass and motion, security, backup,
  updates, licences, developer tools (logs, database, export).

## Done when

The approved screens match on the emulator, and a restored library opens its files.

## Watch

- The repo is public: do not commit the developer password or its hash. Load the hash at build
  time from a secret.
- Developer tools can show and edit the database. Keep them out of reach without the password.
- In-app update needs a releases location; that is still open.
- Quick Preview needs "display over other apps" or a translucent activity; prefer the activity.
