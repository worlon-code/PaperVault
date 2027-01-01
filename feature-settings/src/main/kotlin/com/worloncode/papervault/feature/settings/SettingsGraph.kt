package com.worloncode.papervault.feature.settings

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 03 replaces the placeholder (screens J01 to J32) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.settingsGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Settings) {
        Page(stringResource(R.string.settings_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.settings_title), "Track 03 builds this.")
        }
    }
}
