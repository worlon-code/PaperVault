package com.worloncode.papervault.feature.passwords

import android.content.Context
import com.worloncode.papervault.core.data.AppDatabase
import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.model.SecretCipher
import com.worloncode.papervault.core.model.fake.FakeVault

object PasswordsModule {
    /** Track 04: return the vault over [database] and [cipher]. Until then nothing is kept. */
    @Suppress("UNUSED_PARAMETER")
    fun vault(context: Context, database: AppDatabase, cipher: SecretCipher): PasswordVault = FakeVault()
}
