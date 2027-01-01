package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.mobile

import androidx.compose.runtime.Composable
import com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign.TraktProfilePage

/**
 * Trakt profile for phones and tablets. The profile, the tab chips and the poster
 * grid live in the redesigned settings package; this keeps the navigation call
 * site unchanged.
 */
@Composable
fun MobileTraktProfileScreen(
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    TraktProfilePage(
        onBackClick = onBackClick,
        onMovieClick = onMovieClick,
        onTvShowClick = onTvShowClick
    )
}
