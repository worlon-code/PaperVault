package com.worloncode.papervault.feature.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.os.PersistableBundle
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.worloncode.papervault.core.model.AppLock
import com.worloncode.papervault.core.model.engine.PdfDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import android.graphics.pdf.PdfDocument as PrintedPdf

// Everything that leaves the app. Each call that opens another app forgives the app lock one pause.

/** Its own class, because another module already declares a plain FileProvider. */
class ReaderFiles : FileProvider()

/** Plain files made only to be handed out. */
internal fun outFolder(context: Context) = File(context.cacheDir, "reader/out")

/** Copies of other apps' files, as they came. */
internal fun incomingFolder(context: Context) = File(context.cacheDir, "reader/incoming")

internal fun newFolder(root: File) = File(root, UUID.randomUUID().toString())

private fun uriFor(context: Context, file: File): Uri {
    val authority = "${context.packageName}.reader"
    return try {
        FileProvider.getUriForFile(context, authority, file)
    } catch (e: IllegalArgumentException) {
        // Outside the shared places, such as on an SD card: hand out a copy, as it is.
        val copy = file.inputStream().use { copyIn(it, newFolder(outFolder(context)), file.name, Long.MAX_VALUE) }
        FileProvider.getUriForFile(context, authority, copy)
    }
}

private fun typeOf(file: File): String =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "application/octet-stream"

private fun start(context: Context, lock: AppLock, intent: Intent): Boolean = try {
    lock.exemptNextPause()
    context.startActivity(intent)
    true
} catch (e: RuntimeException) {
    false
}

/** Share (`ACTION_SEND`) or "Open with" (`ACTION_VIEW`) for a file. False when it cannot be done. */
internal suspend fun handOut(context: Context, lock: AppLock, file: File, view: Boolean): Boolean {
    val uri = try {
        withContext(Dispatchers.IO) { uriFor(context, file) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        return false
    }
    val type = typeOf(file)
    val intent = if (view) {
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, type)
    } else {
        Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
    }
    intent.clipData = ClipData.newRawUri(file.name, uri)
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    val chooser = Intent.createChooser(intent, file.name)
    // "Open with" must not offer our own Quick Preview.
    if (view) chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, QuickPreviewActivity::class.java)))
    return start(context, lock, chooser)
}

internal fun translate(context: Context, lock: AppLock, text: String): Boolean =
    start(context, lock, Intent.createChooser(Intent(Intent.ACTION_TRANSLATE).putExtra(Intent.EXTRA_TEXT, text), null))

/** Only for addresses [opensOutside] allows, after the person has seen it. */
internal fun openLink(context: Context, lock: AppLock, address: String): Boolean =
    start(context, lock, Intent(Intent.ACTION_VIEW, Uri.parse(address)))

internal fun copyText(context: Context, text: String, sensitive: Boolean) {
    val clip = ClipData.newPlainText("", text)
    if (sensitive) {
        clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

/**
 * Prints [document]. An unlocked file is handed over as it is. A locked one is drawn as pictures,
 * straight into the print service's file, because that service cannot take a password.
 */
internal fun printDocument(
    context: Context,
    lock: AppLock,
    name: String,
    document: PdfDocument,
    path: String,
    scope: CoroutineScope,
    tooLong: String,
): Boolean = try {
    val locked = document.info.passwordLocked || document.info.certificateLocked
    lock.exemptNextPause()
    context.getSystemService(PrintManager::class.java).print(name, PrintPages(name, document, File(path), locked, scope, tooLong), null)
    true
} catch (e: RuntimeException) {
    false
}

private class PrintPages(
    private val name: String,
    private val document: PdfDocument,
    private val file: File,
    private val asPictures: Boolean,
    private val scope: CoroutineScope,
    /** What the print dialog says when a locked file has too many pages to draw. */
    private val tooLong: String,
) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal.isCanceled) return callback.onLayoutCancelled()
        val info = PrintDocumentInfo.Builder(name)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(document.pages)
            .build()
        callback.onLayoutFinished(info, oldAttributes != newAttributes)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback,
    ) {
        val job = scope.launch {
            try {
                if (asPictures) {
                    val chosen = (0 until document.pages).filter { i -> pages.any { i >= it.start && i <= it.end } }
                    if (chosen.size > MAX_PRINTED_PICTURES) {
                        callback.onWriteFailed(tooLong)
                        return@launch
                    }
                    draw(chosen, destination)
                    callback.onWriteFinished(pages)
                } else {
                    withContext(Dispatchers.IO) {
                        FileOutputStream(destination.fileDescriptor).use { out -> file.inputStream().use { it.copyTo(out) } }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            } catch (e: CancellationException) {
                callback.onWriteCancelled()
                throw e
            } catch (e: Exception) {
                callback.onWriteFailed(null)
            } catch (e: OutOfMemoryError) {
                callback.onWriteFailed(null)
            }
        }
        cancellationSignal.setOnCancelListener { job.cancel() }
    }

    /** Android keeps every drawn page in memory until the file is written, hence [printWidth]. */
    private suspend fun draw(chosen: List<Int>, destination: ParcelFileDescriptor) = withContext(Dispatchers.Default) {
        val out = PrintedPdf()
        try {
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            for (i in chosen) {
                val size = document.size(i)
                val image = document.render(i, printWidth(size, chosen.size))
                val bitmap = Bitmap.createBitmap(image.pixels, image.width, image.height, Bitmap.Config.RGB_565)
                val width = size.width.toInt().coerceAtLeast(1)
                val height = size.height.toInt().coerceAtLeast(1)
                val page = out.startPage(PrintedPdf.PageInfo.Builder(width, height, i + 1).create())
                page.canvas.drawBitmap(bitmap, null, Rect(0, 0, width, height), paint)
                out.finishPage(page)
            }
            withContext(Dispatchers.IO) { FileOutputStream(destination.fileDescriptor).use { out.writeTo(it) } }
        } finally {
            out.close()
        }
    }
}
