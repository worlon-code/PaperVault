package com.worloncode.papervault.feature.backup

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import com.worloncode.papervault.core.backup.*
import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import java.time.Instant
import java.util.UUID

internal enum class Screen {
    Welcome, Home, Create, Ready, Pick, Open, Damaged, Passwords, Rename, Documents, Replace, Restored,
    Connect, Drive, Signatures, Working, Parts, Summary, Delete, Offline, Choose, Confirm, DrivePhrase, Disconnect
}

internal enum class RestoreMode { Add, Choose, Replace }

internal class BackupState(private val services: AppServices, application: Application) : AndroidViewModel(application) {
    private val app: Application get() = getApplication()
    private val codec = BackupFiles()
    private val client = DriveClient(app)
    private val drive by lazy {
        val id = services.settings.getString("backup.device") ?: UUID.randomUUID().toString().also {
            services.settings.putString("backup.device", it)
        }
        DriveBackups(client, Build.MODEL, id)
    }
    var screen by mutableStateOf(Screen.Home)
    var error by mutableStateOf<String?>(null)
    private val running = AtomicLong(0)
    val operation: Long get() = running.get()
    var consent by mutableStateOf<IntentSenderRequest?>(null)
    var account by mutableStateOf<String?>(null)
    var files by mutableStateOf(emptyList<DriveBackup>())
    var selected by mutableStateOf<DriveBackup?>(null)
    var removing by mutableStateOf(emptySet<DriveBackup>())
    /** True while the user is ticking Drive backups to delete. Nothing is ticked for them. */
    var choosing by mutableStateOf(false)
    var kind by mutableStateOf(BackupKind.Documents)
    var output by mutableStateOf<ByteArray?>(null)
    /** Saved passwords this phone could not read, so the backup just made does not hold them. */
    var leftOut by mutableIntStateOf(0)
    var filename by mutableStateOf("")
    private var input by mutableStateOf<ByteArray?>(null)
    var passwordPlan by mutableStateOf<PasswordPlan?>(null)
    var choices = mutableStateMapOf<Int, String>()
    var renameIndex by mutableIntStateOf(0)
    var libraryPlan by mutableStateOf<LibraryPlan?>(null)
    var mode by mutableStateOf(RestoreMode.Add)
    var chosen by mutableStateOf(emptySet<String>())
    var settings by mutableStateOf(false)
    private var undo by mutableStateOf<LibraryUndo?>(null)
    var summary by mutableStateOf(emptyList<Pair<String, String>>())
    var includeOwn by mutableStateOf(true)
    var includeDrawn by mutableStateOf(true)
    var parts by mutableStateOf(setOf("Documents and settings", "Passwords", "Digital signature"))
    var cloud by mutableStateOf<BackupParts?>(null)
    private var phrase by mutableStateOf("")
    private var driveAction by mutableStateOf(Screen.Drive)
    private var previous by mutableStateOf(Screen.Home)
    var workTitle by mutableStateOf("")

    override fun onCleared() {
        services.jobs.cancel(operation)
    }

    fun show(next: Screen) {
        error = null
        screen = next
    }

    fun reset(next: Screen = Screen.Home) {
        input = null
        output = null
        leftOut = 0
        passwordPlan = null
        choices.clear()
        libraryPlan = null
        undo = null
        cloud = null
        phrase = ""
        summary = emptyList()
        selected = null
        removing = emptySet()
        choosing = false
        parts = setOf("Documents and settings", "Passwords", "Digital signature")
        show(next)
    }

    fun back() {
        when (screen) {
            Screen.Rename -> show(Screen.Passwords)
            Screen.Choose, Screen.Replace -> show(Screen.Documents)
            Screen.Damaged -> show(if (selected == null) Screen.Open else Screen.DrivePhrase)
            Screen.DrivePhrase -> if (selected == null) show(Screen.Signatures) else reset(Screen.Drive)
            Screen.Delete, Screen.Disconnect, Screen.Signatures, Screen.Parts -> reset(Screen.Drive)
            Screen.Offline -> reset(if (account == null) Screen.Connect else Screen.Drive)
            Screen.Confirm -> {
                selected = null
                removing = emptySet()
                show(previous)
            }
            Screen.Working -> services.jobs.cancel(operation)
            Screen.Restored -> finishDocuments()
            Screen.Drive -> if (choosing) toggleChoosing() else reset(if (selected != null) Screen.Drive else Screen.Home)
            else -> reset(if (selected != null || screen == Screen.Summary && account != null) Screen.Drive else Screen.Home)
        }
    }

    private fun work(title: String, task: suspend ((Progress) -> Unit) -> Unit) {
        if (!running.compareAndSet(0, -1)) return
        val origin = screen
        workTitle = title
        show(Screen.Working)
        val id = services.jobs.start(title) { report ->
            try {
                task(report)
            } catch (e: CancellationException) {
                when {
                    undo != null && origin != Screen.Restored -> show(Screen.Restored)
                    cloud != null && origin == Screen.Passwords && passwordPlan == null -> show(Screen.Parts)
                    cloud != null && origin == Screen.Restored -> show(Screen.Parts)
                    else -> show(origin)
                }
                throw e
            } catch (_: BackupMemoryError) {
                show(origin)
                error = "Not enough memory to process this backup."
            } catch (_: BackupUnreadable) {
                show(Screen.Damaged)
            } catch (_: OutOfMemoryError) {
                show(origin)
                error = "Not enough memory to process this backup."
            } catch (_: StackOverflowError) {
                show(Screen.Damaged)
            } catch (_: java.io.IOException) {
                show(if (origin in listOf(Screen.Confirm, Screen.DrivePhrase, Screen.Delete, Screen.Disconnect)) Screen.Offline else origin)
                error = "Check the connection and try again."
            } catch (_: Exception) {
                show(origin)
                error = "Could not finish. Check the backup and try again."
            } finally {
                running.set(0)
            }
            null
        }
        running.compareAndSet(-1, id)
    }

    private suspend fun identify(passwords: Boolean): Boolean {
        val allowed = withContext(Dispatchers.Main.immediate) {
            services.identity.confirm(if (passwords) "Use saved passwords" else "Use your Drive backups", passwords)
        }
        if (!allowed) error = "Authentication required"
        return allowed
    }

    private suspend fun readPasswords() = PasswordPlan(services.passwords, emptyList()).snapshot()

    private suspend fun sealPasswords(rows: List<SavedPassword>, key: String): ByteArray? {
        if (rows.isEmpty()) return null
        return codec.seal(BackupKind.Passwords, Payloads.encodePasswords(rows), mapOf("count" to rows.size), key)
    }

    private suspend fun documents(key: String): ByteArray {
        val library = services.library
        val items = library.all()
        val recents = library.recents.first()
        val json = Payloads.encodeDocuments(items, recents, services.settings.settings.value)
        return codec.seal(BackupKind.Documents, json, mapOf("documentCount" to items.size, "recentCount" to recents.size), key)
    }

    fun create(key: String) = work("Backing up") {
        if (kind == BackupKind.Passwords && !identify(true)) {
            screen = Screen.Create
            return@work
        }
        val passwords = if (kind == BackupKind.Passwords) readPasswords() else null
        leftOut = passwords?.leftOut ?: 0
        output = if (passwords != null) sealPasswords(passwords.rows, key) else documents(key)
        if (output == null) {
            show(Screen.Create)
            error = nothingToBackUpMessage(leftOut)
            return@work
        }
        filename = if (kind == BackupKind.Passwords) "passwords-${System.currentTimeMillis()}.json"
        else "docs-settings-backup-${Instant.now().toString().replace(':', '-')}.pwdbak"
        show(Screen.Ready)
    }

    fun save(uri: Uri) = work("Saving") {
        val bytes = checkNotNull(output)
        app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }
        reset()
    }

    suspend fun localFiles() = withContext(Dispatchers.IO) {
        val folder = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS),
            "PDF Manager/Backup")
        try {
            services.files.list(folder.absolutePath).filterNot { it.isFolder }.sortedByDescending { it.modified }
        } catch (_: java.io.IOException) {
            emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    fun pick(path: String) = work("Reading backup") {
        input = services.files.openRead(path).use { it.readBackup() }
        show(Screen.Open)
    }

    fun pick(uri: Uri) = work("Reading backup") {
        input = app.contentResolver.openInputStream(uri)!!.use { it.readBackup() }
        show(Screen.Open)
    }

    private suspend fun review(opened: OpenedBackup) {
        if (opened.kind == BackupKind.Passwords) {
            val rows = Payloads.passwords(opened.json)
            passwordPlan = PasswordPlan(services.passwords, rows).review()
            show(Screen.Passwords)
        } else {
            val data = Payloads.documents(opened.json)
            val items = data.items.map { item ->
                val path = item.sourcePath
                if (path == null) item else item.copy(missing = !File(path).canRead())
            }
            libraryPlan = LibraryPlan(services.library.all(), DocumentBackup(items, data.recents, data.settings, data.incomplete))
            chosen = emptySet()
            mode = RestoreMode.Add
            settings = false
            show(Screen.Documents)
        }
    }

    fun open(key: String) = work("Opening backup") {
        val opened = codec.open(checkNotNull(input), key)
        if (opened.kind == BackupKind.Passwords && !identify(true)) {
            screen = Screen.Open
            return@work
        }
        review(opened)
    }

    fun restorePasswords() = work("Restoring passwords") {
        if (!identify(true)) {
            screen = Screen.Passwords
            return@work
        }
        val message = try {
            "${checkNotNull(passwordPlan).apply(choices)} restored"
        } catch (e: ImportFailure) {
            "${e.saved} restored. Some passwords could not be restored."
        }
        summary += "Passwords" to message
        passwordPlan = null
        if (cloud != null) {
            parts = parts - "Passwords"
            nextPart()
        } else show(Screen.Summary)
    }

    fun restoreDocuments() = work("Restoring documents") {
        val plan = checkNotNull(libraryPlan)
        val library = services.library
        val selection = if (mode == RestoreMode.Choose) chosen else null
        val before = library.all().size
        undo = try {
            plan.apply(library, selection, mode == RestoreMode.Replace)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (cloud == null) throw IllegalStateException("Review the library again")
            summary += "Documents" to "Could not be restored"
            parts = parts - "Documents and settings"
            nextPart()
            return@work
        }
        val items = library.all()
        val added = if (mode == RestoreMode.Replace) plan.additions.size else items.size - before
        val summaryIndex = summary.size
        summary += "Documents" to "$added added"
        val paths = items.mapNotNull { it.sourcePath }.toSet()
        val recent = library.recents.first().associateBy { it.path }.toMutableMap()
        var count = 0
        for (item in plan.data.recents) {
            if (item.path !in paths && !File(item.path).canRead()) continue
            if ((recent[item.path]?.openedAt ?: Long.MIN_VALUE) >= item.openedAt) continue
            try {
                library.opened(item)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                summary += "Recents" to "Some could not be restored"
                break
            }
            recent[item.path] = item
            count++
        }
        if (settings) {
            try {
                services.settings.update { it.applyBackupMap(plan.data.settings) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                summary += "Settings" to "Could not be restored"
                settings = false
            }
        }
        summary = summary.toMutableList().apply {
            this[summaryIndex] = "Documents" to ("$added added, $count recent" + if (settings) ", settings" else "")
        }
        show(Screen.Restored)
    }

    fun undo() = work("Undoing library changes") {
        if (!checkNotNull(undo).restore(services.library)) {
            show(Screen.Restored)
            error = "The library changed. Undo is unavailable."
            return@work
        }
        summary = summary.filterNot { it.first == "Documents" }
        if (settings) summary += "Settings" to "Restored"
        undo = null
        show(Screen.Documents)
    }

    fun finishDocuments() = work("Restoring backup") {
        undo = null
        libraryPlan = null
        if (cloud != null) {
            parts = parts - "Documents and settings"
            nextPart()
        } else reset()
    }

    fun toggleChoosing() {
        choosing = !choosing
        removing = emptySet()
    }

    fun authorize(action: Screen) {
        previous = screen
        if (action != Screen.DrivePhrase) selected = null
        if (action != Screen.Delete) {
            removing = emptySet()
            choosing = false
        }
        driveAction = action
        show(Screen.Confirm)
    }

    fun connect() = work("Connecting to Google Drive") {
        if (!identify(false)) {
            screen = Screen.Confirm
            return@work
        }
        consent = client.connect()
        if (consent == null) connected() else show(Screen.Confirm)
    }

    fun accept(intent: Intent?) = work("Connecting to Google Drive") {
        if (intent == null) {
            selected = null
            removing = emptySet()
            show(previous)
            return@work
        }
        client.accept(intent)
        connected()
    }

    private suspend fun connected() {
        val current = client.account()
        val listed = drive.list()
        if (account != null && account != current || selected != null && selected !in listed || !listed.containsAll(removing)) {
            account = current
            files = listed
            reset(Screen.Drive)
            error = "The account or backup changed. Select your backup again."
            return
        }
        account = current
        files = listed
        show(driveAction)
    }

    fun disconnect() = work("Disconnecting") {
        client.disconnect()
        account = null
        files = emptyList()
        reset(Screen.Connect)
    }

    fun delete() = work("Deleting backup") {
        for (backup in removing) {
            drive.delete(backup.file)
            removing = removing - backup
        }
        files = drive.list()
        reset(Screen.Drive)
    }

    fun upload(key: String) = work("Backing up") { report ->
        if (!identify(true)) {
            screen = Screen.DrivePhrase
            return@work
        }
        val signatures = services.signatures
        val own = if (includeOwn) signatures.own() else null
        val drawn = if (includeDrawn) signatures.drawn() else emptyList()
        report(Progress(20, 100, "Encrypting"))
        val passwords = readPasswords()
        val data = BackupParts(documents(key), sealPasswords(passwords.rows, key), own?.first, own?.second,
            if (drawn.isEmpty()) null else Payloads.encodeDrawn(drawn))
        val sealed = codec.sealDrive(data, key)
        report(Progress(40, 100, "Uploading"))
        // An older backup may hold the only readable copy of a password left out of this one.
        drive.upload(sealed, prune = passwords.leftOut == 0) { progress ->
            report(Progress(progress, 100, "Checking the upload"))
        }
        // The backup is on Drive now: a failed refresh must not hide what it left out.
        val listed = try {
            drive.list()
        } catch (_: java.io.IOException) {
            null
        }
        if (listed != null) files = listed
        reset(Screen.Drive)
        leftOut = passwords.leftOut
        if (listed == null) error = "Backed up. The list of backups could not be refreshed."
    }

    fun fetch(key: String) = work("Downloading backup") {
        val bytes = drive.download(checkNotNull(selected).file)
        cloud = codec.openDrive(bytes, key)
        val data = checkNotNull(cloud)
        parts = parts.filterTo(mutableSetOf()) { name ->
            when (name) {
                "Passwords" -> data.passwords != null
                "Documents and settings" -> data.documents != null
                else -> data.signature != null || data.certificate != null
            }
        }
        phrase = key
        if (parts.isEmpty() && data.drawn != null) parts = setOf("Drawn signatures")
        show(Screen.Parts)
    }

    fun restoreParts() = work("Restoring backup") {
        if ("Passwords" in parts && !identify(true)) {
            screen = Screen.Parts
            return@work
        }
        nextPart()
    }

    private suspend fun nextPart() {
        val data = checkNotNull(cloud)
        for (name in parts) {
            try {
                when (name) {
                    "Passwords", "Documents and settings" -> {
                        val pw = name == "Passwords"
                        val bytes = if (pw) data.passwords else data.documents
                        val opened = codec.open(checkNotNull(bytes), phrase)
                        check(opened.kind == if (pw) BackupKind.Passwords else BackupKind.Documents)
                        review(opened)
                        return
                    }
                    "Digital signature" -> {
                        // Replacing it cannot be undone, so the one already here stays.
                        if (services.signatures.own() != null) {
                            summary += name to "Kept the signature already on this phone"
                        } else {
                            services.signatures.setOwn(checkNotNull(data.signature), checkNotNull(data.certificate))
                            summary += name to "Restored"
                        }
                    }
                    "Drawn signatures" -> {
                        val count = restoreDrawn(Payloads.drawn(checkNotNull(data.drawn)))
                        summary += name to "$count restored"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                summary += name to "Could not be restored"
            }
            parts = parts - name
        }
        phrase = ""
        cloud = null
        show(Screen.Summary)
    }

    private suspend fun restoreDrawn(rows: List<Signature>): Int {
        val existing = services.signatures.drawn().toMutableList()
        val before = existing.size
        for (row in rows) {
            if (existing.any { it.png.contentEquals(row.png) }) continue
            var name = row.name
            var id = row.id
            var suffix = 2
            while (existing.any { it.name.equals(name, true) }) name = "${row.name} (${suffix++})"
            suffix = 2
            while (existing.any { it.id == id }) id = "${row.id}-${suffix++}"
            val signature = row.copy(name = name, id = id)
            try {
                services.signatures.addDrawn(signature)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                summary += "Drawn signatures" to "Some could not be restored"
                break
            }
            existing.add(signature)
        }
        return existing.size - before
    }
}
