package com.worloncode.papervault.feature.reader

import com.worloncode.papervault.core.model.LibraryItem
import java.io.File
import java.io.IOException
import java.io.InputStream

// A file another app hands over (screens B43 to B50).

/**
 * Only `content:` addresses of other apps. A `file:` address, or one of our own providers, could
 * point at PaperVault's private files. [packageOf] says which package holds an authority; ours are
 * always known to it, so an unknown one is not ours.
 */
internal fun acceptableAddress(scheme: String?, authority: String?, ownPackage: String, packageOf: (String) -> String?): Boolean {
    if (scheme != "content" || authority.isNullOrEmpty()) return false
    // "content://0@authority" reaches the same provider as "content://authority".
    val plain = authority.substringAfterLast('@')
    if (plain.isEmpty() || plain == ownPackage || plain.startsWith("$ownPackage.")) return false
    return packageOf(plain) != ownPackage
}

private const val MAX_NAME_BYTES = 200

/** The most that is copied from another app: half the free space, and never more than 1 GB. */
internal fun copyLimit(free: Long): Long = (free / 2).coerceIn(0L, 1L shl 30)

/** The sender's name for the file, made safe to use as one of ours. */
internal fun safeName(name: String?, fallback: String = "Document.pdf", extension: String? = "pdf"): String {
    val clean = name.orEmpty().substringAfterLast('/').substringAfterLast('\\')
        .filter { it >= ' ' && it != '\u007f' && it !in ":*?\"<>|" }
        .trim().trimStart('.').trim()
    // File names are limited in bytes, and many scripts take three a character.
    var base = clean.ifEmpty { fallback }
    while (base.toByteArray().size > MAX_NAME_BYTES) base = base.drop(if (base[0].isHighSurrogate()) 2 else 1)
    base = base.trimStart('.', ' ')
    return if (extension == null || base.endsWith(".$extension", ignoreCase = true)) base else "$base.$extension"
}

/** Copies [input] to [name] in the new folder [folder]. Nothing is left behind if it fails. */
internal fun copyIn(input: InputStream, folder: File, name: String, limit: Long, check: () -> Unit = {}): File {
    if (!folder.mkdirs() && !folder.isDirectory) throw IOException("No folder for the file")
    val file = File(folder, name)
    var done = false
    try {
        file.outputStream().use { out ->
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                check()
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > limit) throw IOException("The file is too large for the free space")
                out.write(buffer, 0, n)
            }
        }
        done = true
    } finally {
        if (!done) folder.deleteRecursively()
    }
    return file
}

internal const val KEEP_COPIES_MS = 24L * 60 * 60 * 1000

/** Removes copies made more than a day ago. */
internal fun cleanOld(folder: File, now: Long) {
    folder.listFiles()?.forEach { if (now - it.lastModified() > KEEP_COPIES_MS) it.deleteRecursively() }
}

private fun sameBytes(a: File, b: File): Boolean {
    if (a.length() != b.length()) return false
    a.inputStream().buffered().use { x ->
        b.inputStream().buffered().use { y ->
            while (true) {
                val i = x.read()
                if (i != y.read()) return false
                if (i < 0) return true
            }
        }
    }
}

/** The library's file with the same bytes as [file], if it holds one: that copy is opened instead. */
internal fun inLibrary(file: File, items: List<LibraryItem>): String? =
    items.asSequence().filter { !it.isFolder && !it.missing }.mapNotNull { it.sourcePath }.map(::File)
        .firstOrNull { it.isFile && runCatching { sameBytes(file, it) }.getOrDefault(false) }?.path
