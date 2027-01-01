package com.worloncode.papervault.core.model

data class LogLine(val time: Long, val level: Char, val tag: String, val message: String)

interface AppLog {
    fun info(tag: String, message: String)
    fun warn(tag: String, message: String)
    fun error(tag: String, message: String, cause: Throwable? = null)
    fun lines(): List<LogLine>
    fun clear()
}

// "pin" only as a word of its own, so that "spin" and "mapping" are left alone.
private val secret = Regex(
    "(?i)((?:(?<![a-z])pin|password|passphrase|secret|token|answer)[\\w-]*[\"']?\\s*[=:]\\s*)(\"[^\"]*\"|'[^']*'|[^,;}&\\n]+)",
)

/** Blanks what follows words such as "password=" before anything is kept. Better too much than too little. */
fun redact(message: String): String = message.replace(secret) { it.groupValues[1] + "***" }

/** Behind the developer tools (track 03). */
interface DatabaseInspector {
    suspend fun tables(): List<String>
    suspend fun rows(table: String, limit: Int, offset: Int): List<Map<String, String?>>
    suspend fun update(table: String, rowId: Long, column: String, value: String?)
    suspend fun delete(table: String, rowId: Long)
}
