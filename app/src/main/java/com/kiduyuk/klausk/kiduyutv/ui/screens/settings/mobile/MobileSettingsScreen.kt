package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.mobile

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign.SettingsFlow
import com.kiduyuk.klausk.kiduyutv.viewmodel.SettingsViewModel

/**
 * Phone and tablet settings. The layout lives in the redesign package; this entry
 * point keeps the navigation call site unchanged.
 */
@Composable
fun MobileSettingsScreen(
    onBackClick: () -> Unit,
    onMyListClick: () -> Unit = {},
    onNavigateToTraktProfile: () -> Unit = {},
    onNavigateToLicenses: () -> Unit = {},
    onNavigateToLiveTv: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel()
) {
    SettingsFlow(
        onBackClick = onBackClick,
        onMyListClick = onMyListClick,
        onNavigateToTraktProfile = onNavigateToTraktProfile,
        onNavigateToLicenses = onNavigateToLicenses,
        onNavigateToLiveTv = onNavigateToLiveTv,
        viewModel = viewModel
    )
}
