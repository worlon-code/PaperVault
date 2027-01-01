package com.worloncode.papervault.feature.files

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 05 replaces the placeholder (screens N01 to N36) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.filesGraph(navigator: Navigator, services: AppServices) {
    composable(Route.PickFolder) {
        Page(stringResource(R.string.files_title), onBack = { navigator.answer(null) }) {
            MessageState(stringResource(R.string.files_title), "Track 05 builds this picker.")
        }
    }
    composable(Route.PickFiles) {
        Page(stringResource(R.string.files_title), onBack = { navigator.answer(null) }) {
            MessageState(stringResource(R.string.files_title), "Track 05 builds this picker.")
        }
    }
    composable(Route.Files) {
        Page(stringResource(R.string.files_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.files_title), "Track 05 builds this.")
        }
    }
}
