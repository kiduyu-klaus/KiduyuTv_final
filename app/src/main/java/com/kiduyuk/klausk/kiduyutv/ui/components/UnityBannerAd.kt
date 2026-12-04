package com.kiduyuk.klausk.kiduyutv.ui.components

import android.view.Gravity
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.util.UnityAdsManager
import com.unity3d.ads.BannerAd
import com.unity3d.ads.UnityAdsExperimental
import kotlinx.coroutines.delay

private const val BANNER_RETRY_DELAY_MS = 30_000L
private const val MAX_BANNER_RETRIES = 3

@Composable
@OptIn(UnityAdsExperimental::class)
fun UnityBannerAd(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val adsReady by UnityAdsManager.adsReady.collectAsState()
    var reloadToken by remember { mutableIntStateOf(0) }
    var loadFailed by remember { mutableStateOf(false) }
    var retryCount by remember { mutableIntStateOf(0) }

    if (!BuildConfig.UNITY_BANNER_ENABLED || !adsReady) return

    val bannerHeight = with(density) { 50.toDp() }
    val container = remember(context) {
        FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    AndroidView(
        factory = { container },
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
    )

    LaunchedEffect(loadFailed) {
        if (loadFailed) {
            delay(BANNER_RETRY_DELAY_MS)
            loadFailed = false
            reloadToken += 1
        }
    }

    DisposableEffect(container, adsReady, reloadToken) {
        var disposed = false
        var bannerAd: BannerAd? = null
        loadFailed = false

        UnityAdsManager.loadBanner { loadedBanner ->
            if (disposed) return@loadBanner
            if (loadedBanner == null) {
                if (retryCount < MAX_BANNER_RETRIES) {
                    retryCount += 1
                    loadFailed = true
                }
                return@loadBanner
            }

            val bannerView = loadedBanner.view
            if (bannerView == null) {
                if (retryCount < MAX_BANNER_RETRIES) {
                    retryCount += 1
                    loadFailed = true
                }
                return@loadBanner
            }

            retryCount = 0
            (bannerView.parent as? ViewGroup)?.removeView(bannerView)
            container.addView(
                bannerView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
            bannerAd = loadedBanner
        }

        onDispose {
            disposed = true
            bannerAd?.view?.let { view ->
                (view.parent as? ViewGroup)?.removeView(view)
            }
            container.removeAllViews()
            bannerAd = null
        }
    }
}
