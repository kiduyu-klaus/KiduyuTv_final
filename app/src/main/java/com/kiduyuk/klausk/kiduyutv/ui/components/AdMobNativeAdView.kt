package com.kiduyuk.klausk.kiduyutv.ui.components

import android.view.LayoutInflater
import android.view.View
import android.view.KeyEvent
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager

@Composable
fun AdMobNativeAdView(
    modifier: Modifier = Modifier,
    startMuted: Boolean = true,
    onLoadFailed: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreviewMode = LocalInspectionMode.current
    // Retry once consent resolves: gating on the SDK's init state means this
    // placement mounts as soon as the SDK is live, not only on a later visit.
    val isInitialised by AdManager.isInitialisedState.collectAsState()
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }
    var failureReported by remember(context, startMuted) { mutableStateOf(false) }
    val canRequestAd = AdEligibility.canRequestNetwork(
        context,
        AdsConfigurationManager.Network.ADMOB
    )

    fun reportFailure() {
        if (!failureReported) {
            failureReported = true
            onLoadFailed()
        }
    }

    LaunchedEffect(isInitialised, canRequestAd, nativeAd, startMuted) {
        if (!canRequestAd || nativeAd != null || failureReported) return@LaunchedEffect
        delay(if (isInitialised) 15_000L else 10_000L)
        if (!failureReported && nativeAd == null &&
            AdEligibility.canRequestNetwork(
                context,
                AdsConfigurationManager.Network.ADMOB
            )
        ) {
            reportFailure()
        }
    }

    if (isPreviewMode || !isInitialised || !canRequestAd) {
        Box(modifier = modifier)
        return
    }

    DisposableEffect(context, startMuted) {
        var disposed = false
        AdManager.loadNativeAd(
            context = context,
            startMuted = startMuted,
            onLoaded = { ad ->
                if (disposed) {
                    ad.destroy()
                } else {
                    nativeAd?.destroy()
                    nativeAd = ad
                }
            },
            onFailed = {
                if (!disposed) reportFailure()
            }
        )

        onDispose {
            disposed = true
            nativeAd?.destroy()
            nativeAd = null
        }
    }

    nativeAd?.let { ad ->
        AndroidView(
            modifier = modifier,
                factory = { viewContext ->
                (LayoutInflater.from(viewContext)
                    .inflate(R.layout.ad_native, null) as NativeAdView).apply {
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    setOnKeyListener { _, keyCode, event ->
                        if (event.action == KeyEvent.ACTION_UP &&
                            (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                                keyCode == KeyEvent.KEYCODE_ENTER ||
                                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
                        ) {
                            performClick()
                            true
                        } else {
                            false
                        }
                    }
                }
            },
            update = { adView ->
                populateNativeAdView(ad, adView)
            }
        )
    }
}

private fun populateNativeAdView(nativeAd: NativeAd, nativeAdView: NativeAdView) {
    val mediaView = nativeAdView.findViewById<MediaView>(R.id.native_ad_media)
    val headlineView = nativeAdView.findViewById<TextView>(R.id.native_ad_headline)
    val bodyView = nativeAdView.findViewById<TextView>(R.id.native_ad_body)
    val callToActionView = nativeAdView.findViewById<Button>(R.id.native_ad_call_to_action)
    val iconView = nativeAdView.findViewById<ImageView>(R.id.native_ad_icon)
    val priceView = nativeAdView.findViewById<TextView>(R.id.native_ad_price)
    val starRatingView = nativeAdView.findViewById<RatingBar>(R.id.native_ad_stars)
    val storeView = nativeAdView.findViewById<TextView>(R.id.native_ad_store)
    val advertiserView = nativeAdView.findViewById<TextView>(R.id.native_ad_advertiser)

    nativeAdView.mediaView = mediaView
    nativeAdView.headlineView = headlineView
    nativeAdView.bodyView = bodyView
    nativeAdView.callToActionView = callToActionView
    nativeAdView.iconView = iconView
    nativeAdView.priceView = priceView
    nativeAdView.starRatingView = starRatingView
    nativeAdView.storeView = storeView
    nativeAdView.advertiserView = advertiserView

    headlineView.text = nativeAd.headline
    val mediaContent = nativeAd.mediaContent
    if (mediaContent == null) {
        // Meta Native Banner placements do not provide a MediaView asset. The
        // registered app icon below is their required impression asset.
        mediaView.visibility = View.GONE
    } else {
        mediaView.visibility = View.VISIBLE
        mediaView.setMediaContent(mediaContent)
    }

    setTextAsset(bodyView, nativeAd.body)
    setTextAsset(callToActionView, nativeAd.callToAction)
    setTextAsset(priceView, nativeAd.price)
    setTextAsset(storeView, nativeAd.store)
    setTextAsset(advertiserView, nativeAd.advertiser)

    if (nativeAd.icon == null) {
        iconView.visibility = View.GONE
    } else {
        iconView.setImageDrawable(nativeAd.icon?.drawable)
        iconView.visibility = View.VISIBLE
    }

    if (nativeAd.starRating == null) {
        starRatingView.visibility = View.GONE
    } else {
        starRatingView.rating = nativeAd.starRating!!.toFloat()
        starRatingView.visibility = View.VISIBLE
    }

    mediaContent?.videoController?.videoLifecycleCallbacks =
        object : com.google.android.gms.ads.VideoController.VideoLifecycleCallbacks() {
            override fun onVideoEnd() {
                super.onVideoEnd()
            }
        }

    nativeAdView.setNativeAd(nativeAd)
    // NativeAdView owns the advertiser URL. Forwarding a focused TV click to
    // the SDK CTA lets the SDK open that URL without reconstructing it here.
    nativeAdView.setOnClickListener {
        callToActionView.performClick()
    }
}

private fun setTextAsset(view: TextView, value: String?) {
    if (value.isNullOrBlank()) {
        view.visibility = View.GONE
    } else {
        view.text = value
        view.visibility = View.VISIBLE
    }
}
