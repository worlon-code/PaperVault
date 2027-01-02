package com.worloncode.papervault.feature.passwords

import com.worloncode.papervault.core.model.PasswordEntry

internal fun cleanTags(tags: List<String>): List<String> = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

/** The tags typed in one line, split at commas. */
internal fun tagsFrom(text: String): List<String> = cleanTags(text.split(','))

internal enum class AddProblem { NoName, NoPassword, Mismatch }

/** A password is kept exactly as typed; only the name is trimmed. */
internal fun addProblem(name: String, password: String, confirm: String): AddProblem? = when {
    name.isBlank() -> AddProblem.NoName
    password.isEmpty() -> AddProblem.NoPassword
    password != confirm -> AddProblem.Mismatch
    else -> null
}

internal sealed interface Filter {
    data object All : Filter
    data object Favorites : Filter
    data class Tag(val name: String) : Filter
}

internal fun allTags(entries: List<PasswordEntry>): List<String> = entries.flatMap { it.tags }.distinct().sortedBy { it.lowercase() }

/** The rows of the list for what is searched and which chip is on. */
internal fun filtered(entries: List<PasswordEntry>, query: String, filter: Filter): List<PasswordEntry> {
    val wanted = query.trim()
    return entries.filter { entry ->
        val chip = when (filter) {
            Filter.All -> true
            Filter.Favorites -> entry.favorite
            is Filter.Tag -> filter.name in entry.tags
        }
        chip && (wanted.isEmpty() || entry.name.contains(wanted, ignoreCase = true) || entry.tags.any { it.contains(wanted, ignoreCase = true) })
    }
}
