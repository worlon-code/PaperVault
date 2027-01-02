package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.CertificateFile
import com.worloncode.papervault.core.model.engine.DamagedFile
import com.worloncode.papervault.core.model.engine.EngineFailed
import com.worloncode.papervault.core.model.engine.NeedsCertificate
import com.worloncode.papervault.core.model.engine.WrongCertificate
import com.worloncode.papervault.core.model.engine.NeedsPassword
import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.core.model.engine.PdfInput
import java.io.OutputStream
import com.worloncode.papervault.core.model.engine.OfficeDocument
import com.worloncode.papervault.core.model.engine.OfficeEngine
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.PdfEngine
import com.worloncode.papervault.core.model.engine.UnsupportedLock
import com.worloncode.papervault.core.model.engine.WrongPassword
import com.worloncode.papervault.engine.core.DocumentKind
import com.worloncode.papervault.engine.core.MobileException
import com.worloncode.papervault.engine.core.MobileSession
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** [PdfEngine] on the Rust engine: one session for the app. [scratch] is the engine's own folder. */
internal class RustPdfEngine(private val scratch: File) : PdfEngine {
    /** The same session and queues, for Word files, spreadsheets and slides. */
    val office: OfficeEngine = OfficeFiles()

    // Made on first use, so that an app start does not load the native library.
    private val session by lazy {
        // Temporary files left by a killed process.
        scratch.deleteRecursively()
        MobileSession()
    }

    // Opening and saving take the engine's lock, so they queue; drawing runs two at a time.
    private val commands = Dispatchers.IO.limitedParallelism(1)
    private val renders = Dispatchers.Default.limitedParallelism(2)
    private val closing = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun open(path: String, password: String?, certificate: CertificateFile?): PdfDocument =
        closedIfCancelled { opened ->
            val file = File(path).absoluteFile
            if (!file.isFile || !file.canRead()) throw EngineFailed("The file cannot be read")
            var certificateLocked = false
            val info = try {
                val unlocked = certificate?.let {
                    session.openWithCertificate(file.path, File(it.path).absolutePath, it.password)
                }
                certificateLocked = unlocked != null
                unlocked ?: session.open(file.path, password)
            } catch (e: MobileException.NeedsCertificate) {
                throw NeedsCertificate()
            } catch (e: MobileException.WrongCertificate) {
                throw WrongCertificate()
            } catch (e: MobileException.NeedsPassword) {
                throw NeedsPassword()
            } catch (e: MobileException.WrongPassword) {
                throw WrongPassword()
            } catch (e: MobileException.UnsupportedLock) {
                throw UnsupportedLock()
            } catch (e: MobileException) {
                throw DamagedFile(e)
            }
            // The session also opens office files, which are not PDFs.
            if (info.kind != DocumentKind.PDF) {
                session.close(info.id, true)
                throw DamagedFile()
            }
            opened(RustPdfDocument(session, info, certificateLocked, scratch, commands, renders, closing))
        }

    /**
     * A caller that gives up while a file is opening never receives it, so it is closed here:
     * [block] passes what it opened to its argument.
     */
    private suspend fun <T : AutoCloseable> closedIfCancelled(block: ((T) -> T) -> T): T {
        var made: T? = null
        try {
            return withContext(commands) { block { document -> document.also { made = it } } }
        } catch (e: CancellationException) {
            made?.close()
            throw e
        }
    }

    private inner class OfficeFiles : OfficeEngine {
        override suspend fun open(path: String, password: String?): OfficeDocument = closedIfCancelled { opened ->
            val file = File(path).absoluteFile
            if (!file.isFile || !file.canRead()) throw EngineFailed("The file cannot be read")
            val info = try {
                session.open(file.path, password)
            } catch (e: MobileException.NeedsPassword) {
                throw NeedsPassword()
            } catch (e: MobileException.WrongPassword) {
                throw WrongPassword()
            } catch (e: MobileException) {
                throw DamagedFile(e)
            }
            officeDocument(session, info, scratch, commands, renders, closing)?.let(opened) ?: run {
                session.close(info.id, true)
                throw DamagedFile()
            }
        }
    }

    override suspend fun combine(inputs: List<PdfInput>, to: OutputStream, allowUnlocked: Boolean) =
        withContext(commands) {
            require(inputs.size >= 2) { "Combining needs two files or more" }
            // An empty or negative choice would be read by the tool as "all pages".
            require(inputs.all { input -> input.pages?.let { it.isNotEmpty() && it.all { page -> page >= 0 } } != false }) {
                "No pages"
            }
            val paths = inputs.map { File(it.path).absolutePath }
            inputs.forEachIndexed { i, input ->
                if (locked(paths[i], input.password) && !allowUnlocked) {
                    throw NotAllowed("A file is locked, and the result would not be")
                }
            }
            val args = JSONObject().put("paths", JSONArray(paths)).put("open", false)
            args.put("passwords", JSONArray(inputs.map { it.password ?: JSONObject.NULL }))
            val ranges = inputs.map { input -> input.pages?.joinToString(",") { "${it + 1}" } ?: JSONObject.NULL }
            args.put("pages", JSONArray(ranges))
            scratch.mkdirs()
            val out = File.createTempFile("combined", ".pdf", scratch)
            try {
                // The engine writes a new file itself, so it must not exist.
                out.delete()
                try {
                    session.execute("doc_combine", args.put("out", out.path).toString())
                } catch (e: MobileException) {
                    throwIfRefused(e)
                    throw EngineFailed(e.message ?: "The files could not be combined", e)
                }
                out.inputStream().use { it.copyTo(to) }
                to.flush()
            } finally {
                out.delete()
            }
        }

    /** Whether the file has a lock of any kind. Throws as [open] does when it cannot be opened. */
    private fun locked(path: String, password: String?): Boolean =
        try {
            session.hasLock(path, password)
        } catch (e: MobileException.NeedsPassword) {
            throw NeedsPassword()
        } catch (e: MobileException.WrongPassword) {
            throw WrongPassword()
        } catch (e: MobileException.UnsupportedLock) {
            throw UnsupportedLock()
        } catch (e: MobileException.NeedsCertificate) {
            throw NeedsCertificate()
        } catch (e: MobileException) {
            throw DamagedFile(e)
        }

    override suspend fun createCertificate(
        file: CertificateFile,
        name: String,
        email: String?,
        organization: String?,
        years: Int,
    ) = withContext(commands) {
        require(name.isNotBlank()) { "A name is needed" }
        require(file.password.length >= 8) { "The password needs 8 characters or more" }
        val args = JSONObject().put("name", name).put("password", file.password).put("years", years)
        args.put("path", File(file.path).absolutePath)
        email?.let { args.put("email", it) }
        organization?.let { args.put("organization", it) }
        try {
            session.execute("sign_id_create", args.toString())
        } catch (e: MobileException) {
            throw EngineFailed(e.message ?: "The certificate could not be made", e)
        }
        Unit
    }
}
