package com.kiduyuk.klausk.kiduyutv.ui.components

import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.util.UnityAdsManager
import com.unity3d.ads.BannerAd
import com.unity3d.ads.UnityAdsExperimental

@Composable
@OptIn(UnityAdsExperimental::class)
fun UnityBannerAd(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val adsReady by UnityAdsManager.adsReady.collectAsState()
    if (!BuildConfig.UNITY_BANNER_ENABLED || !adsReady) return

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
            .height(50.dp)
    )

    DisposableEffect(container, adsReady) {
        var disposed = false
        var bannerAd: BannerAd? = null

        UnityAdsManager.loadBanner { loadedBanner ->
            if (disposed || loadedBanner == null) return@loadBanner
            val bannerView = loadedBanner.view ?: return@loadBanner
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
