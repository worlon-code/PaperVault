package com.worloncode.papervault.core.data

import com.worloncode.papervault.core.model.AppLog
import com.worloncode.papervault.core.model.LogLine
import com.worloncode.papervault.core.model.redact

/** The last [limit] lines, with secrets blanked. */
class MemoryLog(private val limit: () -> Int) : AppLog {
    private val kept = ArrayDeque<LogLine>()

    @Synchronized
    private fun add(level: Char, tag: String, message: String) {
        kept.addLast(LogLine(System.currentTimeMillis(), level, tag, redact(message)))
        while (kept.size > limit()) kept.removeFirst()
    }

    override fun info(tag: String, message: String) = add('I', tag, message)
    override fun warn(tag: String, message: String) = add('W', tag, message)
    override fun error(tag: String, message: String, cause: Throwable?) =
        add('E', tag, if (cause == null) message else message + ": " + cause.javaClass.simpleName + " " + cause.message)

    @Synchronized override fun lines(): List<LogLine> = kept.toList()
    @Synchronized override fun clear() = kept.clear()
}
