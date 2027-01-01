package com.worloncode.papervault.core.data

import com.worloncode.papervault.core.model.PlaceStore
import com.worloncode.papervault.core.model.ReadingPlace

class RoomPlaces(private val dao: DocumentDao) : PlaceStore {
    override suspend fun get(path: String): ReadingPlace {
        val row = dao.place(path) ?: return ReadingPlace()
        val marks = row.bookmarks.trim('[', ']').split(',').mapNotNull { it.trim().toIntOrNull() }
        return ReadingPlace(row.page, marks)
    }

    override suspend fun set(path: String, place: ReadingPlace) =
        dao.putPlace(PlaceRow(path, place.page, place.bookmarks.joinToString(",", "[", "]")))
}
