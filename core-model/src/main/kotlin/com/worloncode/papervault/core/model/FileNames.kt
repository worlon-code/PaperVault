package com.worloncode.papervault.core.model

/** Whether [name] can be a file's or folder's name: not blank, not "." or "..", and no separators. */
fun isValidFileName(name: String): Boolean {
    val trimmed = name.trim()
    return trimmed.isNotEmpty() && trimmed != "." && trimmed != ".." &&
        trimmed.length <= 255 && trimmed.none { it == '/' || it == '\\' || it.code < 32 }
}

/** [typed], with the extension of [suggested] added back if the user removed or changed it. */
fun keepExtension(typed: String, suggested: String): String {
    val name = typed.trim()
    val extension = suggested.substringAfterLast('.', "")
    return if (extension.isEmpty() || name.endsWith(".$extension", ignoreCase = true)) name else "$name.$extension"
}
