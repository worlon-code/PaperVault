package com.worloncode.papervault.feature.passwords

import android.content.Context
import com.worloncode.papervault.core.data.AppDatabase
import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.model.SecretCipher

object PasswordsModule {
    /** The saved passwords, kept in [database] and locked by [cipher]. */
    @Suppress("UNUSED_PARAMETER")
    fun vault(context: Context, database: AppDatabase, cipher: SecretCipher): PasswordVault =
        RoomPasswordVault(database.passwords(), database.documents(), cipher)
}
