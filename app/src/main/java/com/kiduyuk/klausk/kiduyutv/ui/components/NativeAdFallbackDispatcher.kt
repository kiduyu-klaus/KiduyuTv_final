package com.kiduyuk.klausk.kiduyutv.ui.components

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import java.util.concurrent.atomic.AtomicInteger

/**
 * Selects one native-ad network per placement and advances through the other
 * supported networks only when the selected network fails to load.
 *
 * Unity Ads does not expose a native-ad format through the SDK currently used
 * by the app, so it is intentionally not part of this dispatcher.
 */
object NativeAdFallbackDispatcher {

    private const val TAG = "NativeAdFallbackDispatcher"
    private val nextNetwork = AtomicInteger(0)
    private val allNetworks = listOf(
        NativeAdNetwork.ADMOB,
        NativeAdNetwork.START_IO,
        NativeAdNetwork.INMOBI
    )

    @Composable
    fun Render(
        modifier: Modifier = Modifier
    ) {
        val context = LocalContext.current
        val networkConfig = AdsConfigurationManager.configState.collectAsState().value
        val consentFlowCompleted =
            ConsentManager.consentFlowCompletedState.collectAsState().value
        if (networkConfig == null) {
            Box(modifier = modifier)
            return
        }
        val networks = allNetworks.filter {
            AdEligibility.canRequestNetwork(context, it.network)
        }
        if (networks.isEmpty()) {
            if (consentFlowCompleted) {
                Log.i(TAG, "No eligible native ad networks; showing image fallback")
                NativeAdImageFallback(modifier)
            } else {
                Box(modifier = modifier)
            }
            return
        }
        val initialIndex = remember(networks) { nextNetwork.getAndIncrement().floorMod(networks.size) }
        var networkIndex by remember { mutableIntStateOf(initialIndex) }
        var attempt by remember { mutableIntStateOf(0) }
        var showImageFallback by remember { mutableStateOf(false) }
        val network = networks[networkIndex]

        fun onLoadFailed() {
            if (attempt >= networks.lastIndex) {
                Log.w(TAG, "All native networks failed for placement; showing image fallback")
                showImageFallback = true
                return
            }
            attempt += 1
            networkIndex = (initialIndex + attempt).floorMod(networks.size)
            Log.i(TAG, "Native ${network.displayName} failed; trying ${networks[networkIndex].displayName}")
        }

        if (showImageFallback) {
            NativeAdImageFallback(modifier)
            return
        }

        // If a provider SDK becomes ready after this placement first composes,
        // force the selected component to restart its request cleanly.
        key(network) {
            when (network) {
                NativeAdNetwork.START_IO -> StartAppNativeAdView(
                    modifier = modifier,
                    fallbackToAdMob = false,
                    onLoadFailed = ::onLoadFailed
                )

                NativeAdNetwork.INMOBI -> InMobiNativeAdView(
                    modifier = modifier,
                    onLoadFailed = ::onLoadFailed
                )

                NativeAdNetwork.ADMOB -> AdMobNativeAdView(
                    modifier = modifier,
                    onLoadFailed = ::onLoadFailed
                )
            }
        }

        LaunchedEffect(Unit) {
            Log.i(TAG, "Native placement started with ${network.displayName}")
        }
    }

    private fun Int.floorMod(divisor: Int): Int = Math.floorMod(this, divisor)

    private enum class NativeAdNetwork(
        val displayName: String,
        val network: AdsConfigurationManager.Network
    ) {
        ADMOB("AdMob", AdsConfigurationManager.Network.ADMOB),
        START_IO("Start.io", AdsConfigurationManager.Network.START_IO),
        INMOBI("InMobi", AdsConfigurationManager.Network.INMOBI)
    }
}
