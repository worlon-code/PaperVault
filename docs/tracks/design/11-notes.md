# Plan: Notes and To-Do Lists (I01–I03, I16)

## Scope

Implement notes, to-do/shopping lists, and note folders in `feature-extras` backed by a module-local Room database, matching `docs/design/approved/i-extras.png` and `docs/design/screens.js`:
- **I01** Notes and lists
- **I02** Note editor
- **I03** To-do and shopping list
- **I16** Note folders

Out of scope (omitted rather than shown as non-working controls): Voice (`Voice` chip, `Voice` dock button, voice cards), Photo notes (`Photo notes` chip, `Picture` dock button), Lock (`Locked` chip, `Private note` row), `Format`, mind maps, QR, widgets, and language.

## Files

- `feature-extras/build.gradle.kts` — Enable KSP and Room (`libs.androidx.room.runtime`, `libs.androidx.room.ktx`, `libs.androidx.room.compiler`), `libs.kotlinx.coroutines.android`, `libs.kotlinx.coroutines.test`, and `room.schemaLocation` in `$projectDir/schemas`.
- `feature-extras/schemas/` — Exported Room schema JSON.
- `feature-extras/src/main/kotlin/com/worloncode/papervault/feature/extras/NotesDatabase.kt` — Room entities (`NoteFolderEntity`, `NoteEntity`, `TodoItemEntity`), `NotesDao`, `NotesDatabase` singleton, and `NotesRepository`.
- `feature-extras/src/main/kotlin/com/worloncode/papervault/feature/extras/ExtrasGraph.kt` — Navigation routes: `Route.Extras` (I01), `extras/note/{id}` (I02), `extras/todo/{id}` (I03), `extras/folders` (I16).
- `feature-extras/src/main/kotlin/com/worloncode/papervault/feature/extras/ExtrasScreens.kt` — Composables for I01, I02, I03, I16.
- `feature-extras/src/main/res/drawable/` — Vector icons for folders, plus, share, check, more, pin.
- `feature-extras/src/debug/` — `AndroidManifest.xml` and `NotesPreviewActivity.kt` for light/dark previewing on `emulator-5622`.
- `feature-extras/src/test/kotlin/com/worloncode/papervault/feature/extras/NotesRepositoryTest.kt` — Unit tests for persistence and state operations.

## Data (Room)

- `NoteFolderEntity(id: Long, name: String, createdAt: Long)`
- `NoteEntity(id: Long, folderId: Long?, title: String, body: String, kind: String, tone: String, pinned: Boolean, archived: Boolean, updatedAt: Long)`
- `TodoItemEntity(id: Long, listId: Long, text: String, checked: Boolean, sortOrder: Int)`
- Edits in I02 and I03 persist immediately to Room on change (debounced/async in ViewModel scope + flushed on exit) and use `rememberSaveable` / `ViewModel` so nothing typed is lost on rotation or app close.

## Tests

Unit tests in `NotesRepositoryTest.kt` using an in-memory fake DAO:
- Creating and listing folders with item counts.
- Creating, updating, pinning, archiving, and filtering notes (`All`, `Notes`, `To-do`, `Pinned`, by folder).
- Adding, toggling, clearing ticked items, and archiving a to-do list.

## Order

Build, capture light & dark screenshots on `emulator-5622`, compare against `i-extras.png`, test persistence across leaving/re-entering, and commit/push one screen at a time:
1. **I01** Notes and lists (with Room database + repository + unit tests)
2. **I02** Note editor
3. **I03** To-do and shopping list
4. **I16** Note folders

