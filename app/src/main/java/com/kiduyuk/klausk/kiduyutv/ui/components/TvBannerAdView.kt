package com.kiduyuk.klausk.kiduyutv.ui.components

import android.app.Activity
import android.content.Context
import android.util.Log
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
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

@Composable
fun TvBannerAdView(modifier: Modifier = Modifier) {
    val isPreviewMode = LocalInspectionMode.current
    val focusManager = LocalFocusManager.current
    val context: Context = LocalContext.current
    val activity = context as? Activity
    val screenWidthPx = LocalWindowInfo.current.containerSize.width
    val density = LocalResources.current.displayMetrics.density
    val screenWidthDp = (screenWidthPx / density).toInt().takeIf { it > 0 } ?: 360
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
    val adView = remember(context, screenWidthDp) {
        AdView(context).apply {
            adUnitId = AdUnitIds.TV_BANNER
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, screenWidthDp))
        }
    }

    AndroidView(
        modifier = modifier
            .wrapContentSize()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || event.key != Key.DirectionUp) {
                    false
                } else {
                    // The banner is rendered as a bottom overlay, so Compose's normal
                    // spatial search can stop on a nearby lower row. Continue moving
                    // upward until the topmost reachable control is focused.
                    var moved = false
                    for (step in 0 until 64) {
                        if (!focusManager.moveFocus(FocusDirection.Up)) break
                        moved = true
                    }
                    moved
                }
            },
        factory = { ctx ->
            FrameLayout(ctx).apply {
                val bannerContainer = this
                containerRef.value = bannerContainer
                if (activity == null) {
                    Log.w(TAG, "No Activity available for the banner request")
                }
            }
        }
    )

    val bannerContainer = containerRef.value
    LaunchedEffect(
        bannerContainer,
        canRequestAds,
        adManagerInitialized,
        adsConfigLoaded,
        consentFlowCompleted
    ) {
        if (adsConfigLoaded && activity != null && bannerContainer != null && canRequestAds) {
            BannerFallbackDispatcher.load(
                activity = activity,
                container = bannerContainer,
                adMobView = adView
            )
        }
    }

    LifecycleResumeEffect(adView) {
        adView.resume()
        onPauseOrDispose { adView.pause() }
    }

    DisposableEffect(adView) {
        onDispose {
            val container = containerRef.value
            container?.let { BannerFallbackDispatcher.cancel(it) }
            UnityAdManager.destroyBanner(container)
            WortiseAdManager.destroyBanner(container)
            InMobiAdManager.destroyBanner(container)
            container?.removeAllViews()
            containerRef.value = null
            adView.destroy()
        }
    }
}

private const val TAG = "TvBannerAdView"
