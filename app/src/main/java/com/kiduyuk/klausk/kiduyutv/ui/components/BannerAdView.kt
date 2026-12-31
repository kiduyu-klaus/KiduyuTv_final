package com.kiduyuk.klausk.kiduyutv.ui.components

import android.app.Activity
import android.content.Context
import android.util.Log
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AdUnitIds
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.BannerFallbackDispatcher
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import com.kiduyuk.klausk.kiduyutv.util.InMobiAdManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import com.kiduyuk.klausk.kiduyutv.util.WortiseAdManager
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun BannerAdView(modifier: Modifier = Modifier) {
    val isPreviewMode = LocalInspectionMode.current
    val context: Context = LocalContext.current
    val activity = context as? Activity
    val density = LocalResources.current.displayMetrics.density
    val adManagerInitialized = AdManager.isInitialisedState.collectAsState().value
    val adsConfigLoaded = AdsConfigurationManager.configState.collectAsState().value != null
    val consentFlowCompleted = ConsentManager.consentFlowCompletedState.collectAsState().value
    val canRequestAds = AdEligibility.canRequestAnyNetwork(context)

    if (!adsConfigLoaded || (!canRequestAds && !adManagerInitialized)) {
        Box(modifier = modifier)
        return
    }

    if (isPreviewMode) {
        Box(modifier = modifier) {
            Text(
                text = stringResource(R.string.bannerad_view_start_io_primary_banner_preview),
                modifier = Modifier.align(Alignment.Center)
            )
        }
        return
    }

    val containerRef = remember { mutableStateOf<FrameLayout?>(null) }
    var containerWidthPx by remember { mutableIntStateOf(0) }
    val adView = remember(context) {
        AdView(context).apply { adUnitId = AdUnitIds.PHONE_BANNER }
    }
    // AdView accepts one size for its lifetime and throws on a second call, while
    // the effect below restarts whenever consent, eligibility or SDK init settles.
    // Only the size is pinned; the request still runs again on a restart, which is
    // the retry that AdManager.isInitialisedState exists for.
    val sized = remember { AtomicBoolean(false) }

    AndroidView(
        modifier = modifier.onSizeChanged { containerWidthPx = it.width },
        factory = { ctx ->
            FrameLayout(ctx).apply {
                containerRef.value = this
                if (activity == null) {
                    Log.w(TAG, "No Activity available for the banner request")
                }
            }
        }
    )

    val bannerContainer = containerRef.value
    LaunchedEffect(
        bannerContainer,
        containerWidthPx,
        canRequestAds,
        adManagerInitialized,
        adsConfigLoaded,
        consentFlowCompleted
    ) {
        if (bannerContainer == null || activity == null) return@LaunchedEffect
        if (!adsConfigLoaded || !canRequestAds || containerWidthPx <= 0) return@LaunchedEffect
        if (bannerContainer.childCount > 0) return@LaunchedEffect
        if (BannerFallbackDispatcher.isRunning(bannerContainer)) return@LaunchedEffect

        if (sized.compareAndSet(false, true)) {
            val widthDp = (containerWidthPx / density).toInt()
            adView.setAdSize(adaptiveBannerSize(context, widthDp))
        }
        BannerFallbackDispatcher.load(
            activity = activity,
            container = bannerContainer,
            adMobView = adView
        )
    }

    LifecycleResumeEffect(adView) {
        adView.resume()
        onPauseOrDispose { adView.pause() }
    }

    // Keyed on Unit so cleanup runs only when this stable screen-level host
    // leaves the composition, not during ordinary recomposition.
    DisposableEffect(Unit) {
        onDispose {
            val container = containerRef.value
            container?.let { BannerFallbackDispatcher.cancel(it) }

            // Only this host's placement is released. Another host may be
            // showing a banner from the same network at the same time.
            UnityAdManager.destroyBanner(container)
            WortiseAdManager.destroyBanner(container)
            InMobiAdManager.destroyBanner(container)

            container?.removeAllViews()
            containerRef.value = null
            adView.destroy()
        }
    }
}

/**
 * AdMob will not render an adaptive banner wider than the space it is given,
 * so the size has to come from the container rather than the window.
 */
internal fun adaptiveBannerSize(context: Context, containerWidthDp: Int): AdSize {
    if (containerWidthDp < MIN_ADAPTIVE_WIDTH_DP) return AdSize.BANNER
    return runCatching {
        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, containerWidthDp)
    }.getOrNull() ?: AdSize.BANNER
}

private const val MIN_ADAPTIVE_WIDTH_DP = 320
private const val TAG = "BannerAdView"
