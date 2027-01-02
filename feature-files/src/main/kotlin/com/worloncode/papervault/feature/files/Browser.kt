package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.FileEntry

internal enum class Order { Name, Date, Size }
internal enum class Tab { Folder, Recent, Documents }
internal enum class Kind(val extensions: Set<String>) {
    Any(emptySet()),
    PDF(setOf("pdf")),
    Word(setOf("doc", "docx", "odt", "rtf")),
    Excel(setOf("xls", "xlsx", "csv", "tsv", "ods")),
    Images(setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp")),
    Archives(setOf("zip")),
}

internal class Browser(extensions: List<String>, val many: Boolean) {
    val allowed = extensions.map { it.trim().removePrefix(".").lowercase() }.filter { it.isNotEmpty() }.toSet()
    val selection = linkedSetOf<String>()
    var query = ""
    var kind = Kind.Any
    var week = false
    var large = false
    var order = Order.Name
    var ascending = true

    fun accepts(entry: FileEntry) = !entry.isFolder && (allowed.isEmpty() || entry.extension in allowed)

    fun select(entry: FileEntry) {
        if (!accepts(entry)) return
        if (selection.remove(entry.path)) return
        if (!many) selection.clear()
        selection.add(entry.path)
    }

    fun orderBy(next: Order) {
        ascending = if (order == next) !ascending else true
        order = next
    }

    fun visible(entries: List<FileEntry>, now: Long = System.currentTimeMillis()): List<FileEntry> {
        val term = query.trim()
        val weekAgo = now - 7L * 86400000
        val sort = when (order) {
            Order.Name -> compareBy<FileEntry> { it.name.lowercase() }
            Order.Date -> compareBy<FileEntry> { it.modified }
            Order.Size -> compareBy<FileEntry> { it.size }
        }
        val compare = if (ascending) sort else sort.reversed()
        return entries.filter { entry ->
            entry.name.contains(term, true) && (!week || entry.modified > weekAgo) &&
                (!large || !entry.isFolder && entry.size > 10 * 1024 * 1024) &&
                (entry.isFolder || accepts(entry) && (kind == Kind.Any || entry.extension in kind.extensions))
        }.sortedWith(compareByDescending<FileEntry> { it.isFolder }.then(compare).thenBy { it.name.lowercase() }.thenBy { it.path })
    }
}
