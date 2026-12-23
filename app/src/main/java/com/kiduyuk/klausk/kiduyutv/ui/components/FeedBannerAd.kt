package com.kiduyuk.klausk.kiduyutv.ui.components

import android.app.Activity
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.android.gms.ads.AdView
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AdUnitIds
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.BannerFallbackDispatcher
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay

private val FALLBACK_SLOT_HEIGHT = 50.dp
private const val SETTLE_BEFORE_REQUEST_MS = 400L

/**
 * In-feed banner between phone content sections, the phone counterpart of the
 * TV in-feed placement.
 *
 * The slot runs the banner chain in its in-feed mode, which stops before InMobi
 * because that network holds one banner per process. Unity serves several hosts
 * at once, so the slot keeps the same priority as the persistent bar.
 *
 * The slot keeps no height until a network actually puts a view in the
 * container, so inventory that never arrives leaves no gap in the feed.
 */
@Composable
fun FeedBannerAd(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context as? Activity
    val isPreviewMode = LocalInspectionMode.current
    val density = LocalResources.current.displayMetrics.density
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val adsConfigLoaded = AdsConfigurationManager.configState.collectAsState().value != null
    val adManagerInitialized = AdManager.isInitialisedState.collectAsState().value
    val consentFlowCompleted = ConsentManager.consentFlowCompletedState.collectAsState().value
    val eligible = adsConfigLoaded && AdEligibility.canRequestAnyNetwork(context)

    if (isPreviewMode || activity == null || !eligible) return

    var container by remember { mutableStateOf<FrameLayout?>(null) }
    var containerWidthPx by remember { mutableIntStateOf(0) }
    var slotHeight by remember { mutableStateOf(FALLBACK_SLOT_HEIGHT) }
    var filled by remember { mutableStateOf(false) }
    val adView = remember(context) {
        AdView(context).apply { adUnitId = AdUnitIds.PHONE_BANNER }
    }
    // AdView accepts one size for its lifetime and throws on a second call, while
    // the effect below restarts whenever consent or eligibility settles. Only the
    // size is pinned to the instance; the request still runs again on a restart,
    // because a chain that ended empty has to be retried once consent or the SDK
    // settles. A width change without a recreation leaves the ad to be scaled
    // into the slot.
    val sized = remember { AtomicBoolean(false) }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(if (filled) slotHeight else 0.dp)
            .onSizeChanged { containerWidthPx = it.width },
        factory = { ctx ->
            FrameLayout(ctx).also { container = it }
        }
    )

    val host = container
    LaunchedEffect(host, containerWidthPx, eligible, consentFlowCompleted, adManagerInitialized) {
        if (host == null) return@LaunchedEffect
        // Lazy items compose slightly ahead of the viewport, so a slot that
        // scrolls straight past should not place a request at all.
        delay(SETTLE_BEFORE_REQUEST_MS)
        if (host.childCount > 0) return@LaunchedEffect
        if (BannerFallbackDispatcher.isRunning(host)) return@LaunchedEffect

        if (sized.compareAndSet(false, true)) {
            val widthDp = if (containerWidthPx > 0) {
                (containerWidthPx / density).toInt()
            } else {
                screenWidthDp
            }
            val adSize = adaptiveBannerSize(context, widthDp)
            slotHeight = adSize.height.dp
            adView.setAdSize(adSize)
        }
        BannerFallbackDispatcher.load(
            activity = activity,
            container = host,
            adMobView = adView,
            inFeed = true,
            onFinished = { filled = host.childCount > 0 }
        )
    }

    LifecycleResumeEffect(adView) {
        adView.resume()
        onPauseOrDispose { adView.pause() }
    }

    DisposableEffect(adView) {
        onDispose {
            val host = container
            if (host != null) {
                BannerFallbackDispatcher.cancel(host)
                UnityAdManager.destroyBanner(host)
            }
            (adView.parent as? FrameLayout)?.removeView(adView)
            adView.destroy()
            container = null
        }
    }
}
