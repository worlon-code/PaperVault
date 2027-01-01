package com.worloncode.papervault.core.model

/** Where the reader was in a document, and the user's own bookmarks (track 07). */
data class ReadingPlace(val page: Int = 0, val bookmarks: List<Int> = emptyList())

interface PlaceStore {
    suspend fun get(path: String): ReadingPlace
    suspend fun set(path: String, place: ReadingPlace)
}
