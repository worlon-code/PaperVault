package com.worloncode.papervault.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Raise the version with a tested migration; the schema of each is kept in core-data/schemas. */
@Database(
    entities = [PasswordRow::class, HistoryRow::class, LibraryRow::class, RecentRow::class, SignatureRow::class, FilePasswordRow::class, PlaceRow::class],
    version = 1,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun passwords(): PasswordDao
    abstract fun library(): LibraryDao
    abstract fun documents(): DocumentDao

    companion object {
        fun open(context: Context) = Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "papervault.db").build()
    }
}
