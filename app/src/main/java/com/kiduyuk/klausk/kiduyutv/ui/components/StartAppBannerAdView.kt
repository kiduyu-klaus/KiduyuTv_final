package com.kiduyuk.klausk.kiduyutv.ui.components

import android.app.Activity
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.StartAppAdManager

/**
 * StartApp banner ad wrapped for Jetpack Compose.
 *
 * Renders a StartApp banner inside an [AndroidView].
 * Ads are automatically skipped when the user has disabled them.
 *
 * **Only show ONE banner network per screen.** Do not mix with
 * [BannerAdView], [UnityBannerAdView], or [WortiseBannerAdView]
 * on the same screen.
 *
 * @param modifier Modifier applied to the banner container.
 */
@Composable
fun StartAppBannerAdView(
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(60.dp)
        .padding(vertical = 4.dp)
) {
    val context = LocalContext.current
    val activity = context as? Activity ?: return
    val containerRef = remember { mutableStateOf<android.widget.FrameLayout?>(null) }
    val requestRef = remember { mutableStateOf<StartAppAdManager.InlineRequestHandle?>(null) }

    // Skip rendering if ads are disabled
    if (!AdEligibility.canRequestNetwork(context, AdsConfigurationManager.Network.START_IO)) return

    DisposableEffect(Unit) {
        onDispose {
            StartAppAdManager.cancelInlineRequest(requestRef.value)
            requestRef.value = null
            containerRef.value?.removeAllViews()
            containerRef.value = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            android.widget.FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                containerRef.value = this
                requestRef.value = StartAppAdManager.loadBanner(activity, this)
            }
        }
    )
}
