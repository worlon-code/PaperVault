package com.worloncode.papervault.feature.lock

import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.flow.first

// The only file that talks to androidx.biometric.

/** What the phone has right now. */
internal fun phoneNow(context: Context): Phone {
    val biometric = when (BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK)) {
        BiometricManager.BIOMETRIC_SUCCESS -> Biometric.Ready
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED, BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> Biometric.None
        else -> Biometric.Unavailable
    }
    return Phone(biometric, context.getSystemService(KeyguardManager::class.java).isDeviceSecure)
}

internal sealed interface PromptResult {
    data object Passed : PromptResult
    /** The prompt's other button, "Use PIN". */
    data object Other : PromptResult
    /** Closed without passing. [message] says why, when there is something to say. */
    data class Stopped(val message: String?) : PromptResult
}

/** The prompt on screen, if any. It outlives the activity, which a rotation replaces. */
private var showing: String? = null

/**
 * Shows the system prompt once for each [attempt] and reports how it ended. Leaving the composition
 * closes it, except for a rotation. With [screenLock] the phone's PIN or pattern is accepted too.
 */
@Composable
internal fun SystemPrompt(
    title: String,
    attempt: Int = 0,
    screenLock: Boolean = false,
    otherButton: String? = null,
    onResult: (PromptResult) -> Unit,
) {
    val activity = LocalActivity.current as? FragmentActivity ?: return
    val latest by rememberUpdatedState(onResult)
    val hasOther by rememberUpdatedState(otherButton != null)
    val negative = otherButton ?: stringResource(R.string.lock_cancel)
    val key = "$title/$attempt/$screenLock"
    // Made anew by every activity: this is how a prompt still showing reports to the new one.
    val prompt = remember(activity, key) {
        BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                showing = null
                latest(PromptResult.Passed)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                showing = null
                latest(
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON -> if (hasOther) PromptResult.Other else PromptResult.Stopped(null)
                        BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED -> PromptResult.Stopped(null)
                        else -> PromptResult.Stopped(errString.toString())
                    },
                )
            }
        })
    }
    LaunchedEffect(prompt) {
        // A prompt asked for while the activity is not in front is dropped without a word.
        activity.lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
        if (showing == key) return@LaunchedEffect
        showing = key
        val info = BiometricPrompt.PromptInfo.Builder().setTitle(title).setConfirmationRequired(false)
        if (screenLock) {
            info.setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
        } else {
            info.setAllowedAuthenticators(BIOMETRIC_WEAK).setNegativeButtonText(negative)
        }
        prompt.authenticate(info.build())
    }
    DisposableEffect(prompt) {
        onDispose {
            if (!activity.isChangingConfigurations && showing == key) {
                showing = null
                prompt.cancelAuthentication()
            }
        }
    }
}
