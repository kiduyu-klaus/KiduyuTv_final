package com.kiduyuk.klausk.kiduyutv.ui.components

import android.app.Activity
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AdUnitIds
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import kotlinx.coroutines.delay

private const val TAG = "FeedBannerAd"
private val RESERVED_HEIGHT = 60.dp
private const val SETTLE_BEFORE_REQUEST_MS = 400L

/**
 * In-feed banner between phone content sections, the phone counterpart of the
 * TV in-feed placement.
 *
 * Every slot hosts its own AdMob view rather than running the fallback chain.
 * Unity and InMobi keep a single banner per process and the persistent host in
 * the mobile navigation graph already holds them, so slots coming and going
 * would blank that host and each other. AdMob is the only network that can
 * serve several banner views at once.
 */
@Composable
fun FeedBannerAd(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context as? Activity
    val isPreviewMode = LocalInspectionMode.current
    val density = LocalResources.current.displayMetrics.density
    val adsConfigLoaded = AdsConfigurationManager.configState.collectAsState().value != null
    val consentFlowCompleted = ConsentManager.consentFlowCompletedState.collectAsState().value
    val eligible = adsConfigLoaded && AdEligibility.canRequestNetwork(
        context,
        AdsConfigurationManager.Network.ADMOB
    )

    if (isPreviewMode || activity == null || !eligible) return

    var container by remember { mutableStateOf<FrameLayout?>(null) }
    var containerWidthPx by remember { mutableIntStateOf(0) }
    var collapsed by remember { mutableStateOf(false) }
    val adView = remember(context) {
        AdView(context).apply { adUnitId = AdUnitIds.PHONE_BANNER }
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(if (collapsed) 0.dp else RESERVED_HEIGHT)
            .onSizeChanged { containerWidthPx = it.width },
        factory = { ctx ->
            FrameLayout(ctx).also { container = it }
        }
    )

    val host = container
    LaunchedEffect(host, containerWidthPx, eligible, consentFlowCompleted) {
        if (host == null || containerWidthPx <= 0) return@LaunchedEffect
        // Lazy items compose slightly ahead of the viewport, so a slot that
        // scrolls straight past should not place a request at all.
        delay(SETTLE_BEFORE_REQUEST_MS)
        adView.setAdSize(adaptiveBannerSize(context, (containerWidthPx / density).toInt()))
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                collapsed = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                Log.w(TAG, "Feed banner unavailable: ${error.message}")
                collapsed = true
            }
        }
        (adView.parent as? ViewGroup)?.removeView(adView)
        host.removeAllViews()
        host.addView(adView)
        AdManager.loadBannerAdView(adView) { collapsed = true }
    }

    LifecycleResumeEffect(adView) {
        adView.resume()
        onPauseOrDispose { adView.pause() }
    }

    DisposableEffect(adView) {
        onDispose {
            adView.adListener = null
            (adView.parent as? FrameLayout)?.removeView(adView)
            adView.destroy()
            container = null
        }
    }
}
