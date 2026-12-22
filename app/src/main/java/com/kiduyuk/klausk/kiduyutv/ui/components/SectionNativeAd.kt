package com.kiduyuk.klausk.kiduyutv.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * In-feed advertising placement for TV catalog screens.
 *
 * The placement is focusable so it takes part in D-pad navigation. Phone
 * screens use the single [BannerAdView] host in the mobile navigation graph:
 * a banner cannot live in lazy content, because Compose disposes and
 * recreates those items while the user scrolls, and the ad networks keep one
 * banner view per process.
 */
@Composable
fun SectionNativeAd(modifier: Modifier = Modifier) {
    var isFocused by remember { mutableStateOf(false) }

    NativeAdFallbackDispatcher.Render(
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
