package com.kiduyuk.klausk.kiduyutv.util

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

/** Selects one rewarded provider at a time and preserves reward/dismiss callbacks. */
object RewardedFallbackDispatcher {
    private const val TAG = "RewardedFallbackDispatcher"
    private const val ADMOB_WAIT_MS = 1_500L
    private const val UNITY_WAIT_MS = 1_500L
    private val mainHandler = Handler(Looper.getMainLooper())

    fun show(
        activity: Activity,
        onRewarded: () -> Unit,
        onDismissed: () -> Unit
    ) {
        showMainThread(activity, "rewarded", onRewarded, onDismissed) {
            AdManager.isRewardedReady
        }
    }

    fun showRewardedInterstitial(
        activity: Activity,
        onRewarded: () -> Unit,
        onDismissed: () -> Unit
    ) {
        showMainThread(activity, "rewarded_interstitial", onRewarded, onDismissed) {
            AdManager.isRewardedInterstitialReady
        }
    }

    private fun showMainThread(
        activity: Activity,
        format: String,
        onRewarded: () -> Unit,
        onDismissed: () -> Unit,
        isAdMobReady: () -> Boolean
    ) {
        val task = Runnable {
            showInternal(activity, format, onRewarded, onDismissed, isAdMobReady)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) task.run() else mainHandler.post(task)
    }

    private fun showInternal(
        activity: Activity,
        format: String,
        onRewarded: () -> Unit,
        onDismissed: () -> Unit,
        isAdMobReady: () -> Boolean
    ) {
        val dismissed = AtomicBoolean(false)
        val rewardDelivered = AtomicBoolean(false)
        val finish = {
            if (dismissed.compareAndSet(false, true)) runOnMain(onDismissed)
        }
        val deliverReward = {
            if (!dismissed.get() && rewardDelivered.compareAndSet(false, true)) {
                runOnMain {
                    if (!dismissed.get()) onRewarded()
                }
            }
        }

        if (!AdEligibility.canRequestAnyNetwork(activity)) {
            AdEventReporter.report("reward_unlock", format, "none", "suppressed_ineligible")
            finish()
            return
        }
        if (!FullscreenAdPolicy.canShowFullscreen(activity)) {
            AdEventReporter.report("reward_unlock", format, "none", "suppressed_cooldown")
            finish()
            return
        }

        fun showStandardFallback() {
            if (activity.isFinishing || !AdEligibility.canRequestAnyNetwork(activity)) {
                finish()
                return
            }
            Log.i(TAG, "$format fallback: no rewarded ad after bounded wait; trying standard interstitial")
            AdEventReporter.report(
                "reward_unlock",
                format,
                "none",
                "rewarded_not_ready_fallback_interstitial"
            )
            // Keep rewarded inventory warm for the next explicit support request.
            if (format == "rewarded") AdManager.preloadRewarded(activity)
            else AdManager.preloadRewardedInterstitial(activity)
            if (AdsConfigurationManager.isEnabled(AdsConfigurationManager.Network.UNITY_ADS)) {
                UnityAdManager.preloadAds(activity)
            }
            InterstitialFallbackDispatcher.show(
                activity = activity,
                placement = InterstitialFallbackDispatcher.Placement.CONTENT_TRANSITION,
                onDismissed = finish
            )
        }

        fun showInMobiOrFallback() {
            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.INMOBI)) {
                showStandardFallback()
                return
            }
            if (format == "rewarded" && InMobiAdManager.isRewardedReady) {
                Log.i(TAG, "$format fallback: InMobi")
                AdEventReporter.report("reward_unlock", format, "inmobi", "show_requested")
                InMobiAdManager.showRewarded(
                    activity = activity,
                    onRewarded = deliverReward,
                    onDismissed = finish,
                    onUnavailable = { mainHandler.post { showStandardFallback() } }
                )
            } else {
                InMobiAdManager.preloadAds(activity)
                showStandardFallback()
            }
        }

        fun showStartIoOrFallback() {
            if (activity.isFinishing) {
                finish()
                return
            }
            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.START_IO)) {
                showInMobiOrFallback()
                return
            }
            Log.i(TAG, "$format fallback: Start.io")
            StartAppAdManager.showRewarded(
                activity = activity,
                onRewarded = deliverReward,
                onDismissed = finish,
                onUnavailable = { mainHandler.post { showInMobiOrFallback() } }
            )
        }

        fun showAdMobOrFallback() {
            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.ADMOB)) {
                showStartIoOrFallback()
                return
            }

            fun showReadyAdMob() {
                if (activity.isFinishing) {
                    finish()
                    return
                }
                if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.ADMOB)) {
                    showStartIoOrFallback()
                    return
                }
                if (!isAdMobReady()) {
                    showStartIoOrFallback()
                    return
                }
                Log.i(TAG, "$format fallback: AdMob")
                if (format == "rewarded") {
                    AdManager.showRewarded(activity, deliverReward, finish)
                } else {
                    AdManager.showRewardedInterstitial(activity, deliverReward, finish)
                }
            }

            if (isAdMobReady()) {
                showReadyAdMob()
                return
            }

            Log.i(TAG, "$format AdMob inventory not ready; requesting a bounded preload wait")
            AdInventoryWaiter.awaitReady(
                timeoutMs = ADMOB_WAIT_MS,
                isReady = isAdMobReady,
                requestLoad = {
                    if (format == "rewarded") AdManager.preloadRewarded(activity)
                    else AdManager.preloadRewardedInterstitial(activity)
                },
                shouldContinue = {
                    !activity.isFinishing &&
                        AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.ADMOB)
                },
                onReady = ::showReadyAdMob,
                onTimeout = { showStartIoOrFallback() }
            )
        }

        if (AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.UNITY_ADS)) {
            AdInventoryWaiter.awaitReady(
                timeoutMs = UNITY_WAIT_MS,
                isReady = { UnityAdManager.isRewardedReady },
                requestLoad = { UnityAdManager.preloadAds(activity) },
                shouldContinue = {
                    !activity.isFinishing &&
                        AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.UNITY_ADS)
                },
                onReady = {
                    Log.i(TAG, "$format primary provider: Unity")
                    UnityAdManager.showRewarded(
                        activity = activity,
                        onRewarded = deliverReward,
                        onDismissed = finish,
                        onUnavailable = { mainHandler.post { showAdMobOrFallback() } }
                    )
                },
                onTimeout = { showAdMobOrFallback() }
            )
        } else {
            showAdMobOrFallback()
        }
    }

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) action() else mainHandler.post { action() }
    }
}
