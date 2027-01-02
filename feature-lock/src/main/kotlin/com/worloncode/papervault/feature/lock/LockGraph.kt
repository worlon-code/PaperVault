package com.worloncode.papervault.feature.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.Messages
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Route

private const val NEW_PIN = "lock/pin"
private const val QUESTION = "lock/question"

/** A02, J07 and what J07 leads to. */
fun NavGraphBuilder.lockGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Welcome) {
        val store = LockModule.store(LocalContext.current)
        Welcome(
            onBack = {
                store.firstStartSeen = true
                navigator.back()
            },
            onContinue = {
                store.firstStartSeen = true
                navigator.back()
                navigator.go(Route.BackupWelcome)
            },
        )
    }
    composable(Route.LockSettings) {
        val store = LockModule.store(LocalContext.current)
        val state = services.lock as? LockState ?: return@composable
        LockSettings(
            services,
            store,
            state,
            onBack = navigator::back,
            onNewPin = {
                state.allow(NEW_PIN)
                navigator.go(NEW_PIN)
            },
            onQuestion = {
                state.allow(QUESTION)
                navigator.go(QUESTION)
            },
        )
    }
    composable(NEW_PIN) {
        val store = LockModule.store(LocalContext.current)
        Permitted(services, NEW_PIN, navigator) {
            NewPin(store, onBack = navigator::back, onSet = navigator::back)
        }
    }
    composable(QUESTION) {
        val store = LockModule.store(LocalContext.current)
        val saved = stringResource(R.string.lock_question_saved)
        Permitted(services, QUESTION, navigator) {
            NewQuestion(store, onBack = navigator::back) {
                Messages.show(saved)
                navigator.back()
            }
        }
    }
}

/**
 * Draws a screen only when J07 has just let it through. A screen restored after a lock or a new
 * process, or opened any other way, goes back without being shown.
 */
@Composable
private fun Permitted(services: AppServices, screen: String, navigator: Navigator, content: @Composable () -> Unit) {
    val state = services.lock as? LockState ?: return
    val permit by state.permit.collectAsState()
    if (permit == screen) content() else LaunchedEffect(Unit) { navigator.back() }
}

/** A02. */
@Composable
private fun Welcome(onBack: () -> Unit, onContinue: () -> Unit) {
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize()) {
        Centred {
            Mark(R.drawable.lock_ic_file)
            Headline(stringResource(R.string.lock_welcome_title), stringResource(R.string.lock_welcome_text))
        }
        PrimaryButton(
            stringResource(R.string.lock_continue),
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).padding(bottom = 32.dp),
            onClick = onContinue,
        )
    }
}
