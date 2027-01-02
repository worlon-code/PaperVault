package com.worloncode.papervault.feature.passwords

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.worloncode.papervault.core.model.IdentityGate
import com.worloncode.papervault.core.model.PasswordVault

/**
 * Shows and copies saved passwords, each time after the identity check. A ViewModel, so that a
 * rotation during the check does not refuse it, and so that a password on screen stays out of
 * saved instance state. Run its calls in its viewModelScope.
 */
internal class Reveal : ViewModel() {
    /** The password on screen, if one is. */
    var shown by mutableStateOf<String?>(null)
        private set

    /** Goes up on every [hide], so that a value still being read then is not shown. */
    private var hidden = 0

    fun hide() {
        hidden++
        shown = null
    }

    suspend fun show(vault: PasswordVault, identity: IdentityGate, id: Long, reason: String) {
        if (!identity.confirm(reason, askSecurityQuestion = true)) return
        // Counted from here: the check itself may take the app out of sight and back.
        val asked = hidden
        val value = vault.reveal(id)
        if (asked == hidden) shown = value
    }

    /** The current password, or the old version [oldId]. Null when refused or unreadable. */
    suspend fun read(vault: PasswordVault, identity: IdentityGate, id: Long, oldId: Long?, reason: String): String? =
        if (identity.confirm(reason, askSecurityQuestion = true)) vault.reveal(id, oldId) else null
}
