package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.NeedsPassword
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.PdfEngine
import com.worloncode.papervault.core.model.engine.WrongPassword
import com.worloncode.papervault.engine.core.DocumentInfo
import com.worloncode.papervault.engine.core.DocumentKind
import com.worloncode.papervault.engine.core.MobileException
import com.worloncode.papervault.engine.core.MobileSession
import com.worloncode.papervault.engine.core.TileRect
import java.io.File
import java.io.IOException
import java.io.OutputStream
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** [PdfEngine] on the Rust engine: one session for the app. */
internal class RustPdfEngine(private val cache: File) : PdfEngine {
    // Made on first use, so that an app start does not load the native library.
    private val session by lazy { MobileSession() }

    override suspend fun open(path: String, password: String?): PdfDocument = withContext(Dispatchers.IO) {
        val info = try {
            session.open(File(path).absolutePath, password)
        } catch (e: MobileException.NeedsPassword) {
            throw NeedsPassword()
        } catch (e: MobileException.WrongPassword) {
            throw WrongPassword()
        } catch (e: MobileException) {
            throw IOException(e.message, e)
        }
        if (info.kind != DocumentKind.PDF) {
            session.close(info.id, true)
            throw IOException("Not a PDF file")
        }
        Open(info)
    }

    private inner class Open(private val info: DocumentInfo) : PdfDocument {
        @Volatile private var closed = false

        override val pages: Int get() = info.pages.size

        override fun size(page: Int): PageSize = info.pages[page].let { PageSize(it.width, it.height) }

        override suspend fun render(page: Int, width: Int): IntArray = withContext(Dispatchers.Default) {
            require(width > 0) { "width must be positive" }
            val size = size(page)
            val scale = width / size.width
            val height = (size.height * scale).roundToInt().coerceAtLeast(1)
            val tile = TileRect(0u, 0u, width.toUInt(), ceil(size.height * scale).toInt().coerceAtLeast(1).toUInt())
            val image = session.renderPage(info.id, page.toUInt(), scale, tile)
            toArgb(image.rgba, image.width.toInt(), image.height.toInt(), width, height)
        }

        override suspend fun save(to: OutputStream) = withContext(Dispatchers.IO) {
            val file = File.createTempFile("save", ".pdf", cache)
            try {
                // The engine writes a new file itself, so it must not exist.
                file.delete()
                session.execute("doc_save", JSONObject().put("doc", info.id.toLong()).put("path", file.path).toString())
                file.inputStream().use { it.copyTo(to) }
                Unit
            } finally {
                file.delete()
            }
        }

        @Synchronized
        override fun close() {
            if (closed) return
            closed = true
            session.close(info.id, true)
        }
    }
}

/** The engine's RGBA rows as [width] x [height] ARGB pixels, white where the image is smaller. */
internal fun toArgb(rgba: ByteArray, imageWidth: Int, imageHeight: Int, width: Int, height: Int): IntArray {
    val out = IntArray(width * height) { -1 }
    for (y in 0 until minOf(height, imageHeight)) {
        for (x in 0 until minOf(width, imageWidth)) {
            val i = (y * imageWidth + x) * 4
            out[y * width + x] = (rgba[i + 3].toInt() and 0xFF shl 24) or
                (rgba[i].toInt() and 0xFF shl 16) or
                (rgba[i + 1].toInt() and 0xFF shl 8) or
                (rgba[i + 2].toInt() and 0xFF)
        }
    }
    return out
}
