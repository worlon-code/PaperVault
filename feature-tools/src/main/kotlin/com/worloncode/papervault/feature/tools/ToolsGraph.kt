package com.worloncode.papervault.feature.tools

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 08 replaces the placeholder (screens F01 to F55) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.toolsGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Tools) {
        Page(stringResource(R.string.tools_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.tools_title), "Track 08 builds this.")
        }
    }
}
