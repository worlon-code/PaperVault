package com.worloncode.papervault.feature.scan

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 09 replaces the placeholder (screens G01 to G13) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.scanGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Scan) {
        Page(stringResource(R.string.scan_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.scan_title), "Track 09 builds this.")
        }
    }
}
