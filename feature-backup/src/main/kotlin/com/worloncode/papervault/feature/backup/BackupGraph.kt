package com.worloncode.papervault.feature.backup

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.Route

/** Track 01 replaces the placeholder (screens A03, D01 to D23) and adds its sub-routes here. */
@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.backupGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Backup) {
        Page(stringResource(R.string.backup_title), onBack = navigator::back) {
            MessageState(stringResource(R.string.backup_title), "Track 01 builds this.")
        }
    }
}
