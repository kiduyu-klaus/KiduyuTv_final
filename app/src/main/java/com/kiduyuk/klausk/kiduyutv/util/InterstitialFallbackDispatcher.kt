package com.kiduyuk.klausk.kiduyutv.util

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

/** Selects one interstitial network at a time and guarantees completion. */
object InterstitialFallbackDispatcher {
    private const val TAG = "InterstitialFallbackDispatcher"
    private const val ADMOB_WAIT_MS = 1_500L
    private const val UNITY_WAIT_MS = 1_500L
    private val mainHandler = Handler(Looper.getMainLooper())

    enum class Placement {
        CONTENT_TRANSITION,
        PLAYER_LAUNCH,
        TV_PLAYER_LAUNCH
    }

    fun show(
        activity: Activity,
        placement: Placement = Placement.CONTENT_TRANSITION,
        onDismissed: () -> Unit
    ) {
        val task = Runnable { showOnMain(activity, placement, onDismissed) }
        if (Looper.myLooper() == Looper.getMainLooper()) task.run() else mainHandler.post(task)
    }

    private fun showOnMain(activity: Activity, placement: Placement, onDismissed: () -> Unit) {
        if (placement == Placement.CONTENT_TRANSITION &&
            !FullscreenAdPolicy.shouldRequestContentTransition()
        ) {
            AdEventReporter.report(
                placement.name,
                "interstitial",
                "none",
                "suppressed_transition_debounce"
            )
            onDismissed()
            return
        }
        if (!FullscreenAdPolicy.tryBeginRequest()) {
            AdEventReporter.report(
                placement.name,
                "interstitial",
                "none",
                "suppressed_request_in_progress"
            )
            onDismissed()
            return
        }
        // Every terminal path releases the process-level request guard exactly once.
        val complete = once {
            FullscreenAdPolicy.endRequest()
            onDismissed()
        }
        val fallbackStarted = AtomicBoolean(false)
        if (!AdEligibility.canRequestAnyNetwork(activity)) {
            AdEventReporter.report(placement.name, "interstitial", "none", "suppressed_ineligible")
            complete()
            return
        }
        if (!FullscreenAdPolicy.canShowInterstitial(activity)) {
            AdEventReporter.report(placement.name, "interstitial", "none", "suppressed_cooldown")
            complete()
            return
        }

        fun showAdMobOrFinish() {
            if (!fallbackStarted.compareAndSet(false, true)) return

            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.ADMOB)) {
                complete()
                return
            }

            fun showReadyAdMob() {
                if (activity.isFinishing ||
                    !AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.ADMOB)
                ) {
                    AdEventReporter.report(placement.name, "interstitial", "none", "suppressed_ineligible")
                    complete()
                    return
                }
                if (!AdManager.isInterstitialReady) {
                    AdEventReporter.report(placement.name, "interstitial", "none", "not_ready")
                    complete()
                    return
                }
                Log.i(TAG, "Interstitial fallback: AdMob")
                AdEventReporter.report(placement.name, "interstitial", "admob", "show_requested")
                AdManager.showInterstitial(activity, complete)
            }

            if (AdManager.isInterstitialReady) {
                showReadyAdMob()
                return
            }
            Log.i(TAG, "AdMob interstitial not ready; requesting inventory for a bounded wait")
            AdInventoryWaiter.awaitReady(
                timeoutMs = ADMOB_WAIT_MS,
                isReady = { AdManager.isInterstitialReady },
                requestLoad = { AdManager.preloadInterstitial(activity) },
                shouldContinue = {
                    !activity.isFinishing &&
                        AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.ADMOB)
                },
                onReady = ::showReadyAdMob,
                onTimeout = {
                    if (!activity.isFinishing &&
                        AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.ADMOB)
                    ) {
                        Log.i(TAG, "Interstitial fallback: no AdMob inventory after bounded wait")
                        AdEventReporter.report(placement.name, "interstitial", "none", "not_ready")
                    } else {
                        AdEventReporter.report(
                            placement.name,
                            "interstitial",
                            "none",
                            "suppressed_ineligible"
                        )
                    }
                    complete()
                }
            )
        }

        fun showInMobiOrFallback() {
            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.INMOBI)) {
                showAdMobOrFinish()
                return
            }
            if (InMobiAdManager.isInterstitialReady) {
                Log.i(TAG, "Interstitial fallback: InMobi")
                AdEventReporter.report(placement.name, "interstitial", "inmobi", "show_requested")
                InMobiAdManager.showInterstitial(
                    activity = activity,
                    onDismissed = complete,
                    onUnavailable = { mainHandler.post { showAdMobOrFinish() } }
                )
            } else {
                InMobiAdManager.preloadAds(activity)
                showAdMobOrFinish()
            }
        }

        fun showStartIoOrFallback() {
            if (activity.isFinishing ||
                !AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.START_IO)
            ) {
                showInMobiOrFallback()
                return
            }
            Log.i(TAG, "Interstitial fallback: Start.io")
            AdEventReporter.report(placement.name, "interstitial", "startio", "show_requested")
            StartAppAdManager.showInterstitial(
                activity = activity,
                onDismissed = complete,
                onUnavailable = { mainHandler.post { showInMobiOrFallback() } }
            )
        }

        if (AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.UNITY_ADS)) {
            AdInventoryWaiter.awaitReady(
                timeoutMs = UNITY_WAIT_MS,
                isReady = { UnityAdManager.isInterstitialReady },
                requestLoad = { UnityAdManager.preloadAds(activity) },
                shouldContinue = {
                    !activity.isFinishing &&
                        AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.UNITY_ADS)
                },
                onReady = {
                    Log.i(TAG, "Interstitial primary provider: Unity")
                    AdEventReporter.report(placement.name, "interstitial", "unity", "show_requested")
                    UnityAdManager.showInterstitial(
                        activity = activity,
                        onDismissed = complete,
                        onUnavailable = { mainHandler.post { showStartIoOrFallback() } }
                    )
                },
                onTimeout = { showStartIoOrFallback() }
            )
        } else {
            showStartIoOrFallback()
        }
    }

    private fun once(callback: () -> Unit): () -> Unit {
        val invoked = AtomicBoolean(false)
        return {
            if (invoked.compareAndSet(false, true)) {
                if (Looper.myLooper() == Looper.getMainLooper()) callback()
                else mainHandler.post { callback() }
            }
        }
    }
}
