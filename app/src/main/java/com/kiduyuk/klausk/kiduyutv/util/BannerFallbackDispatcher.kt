package com.kiduyuk.klausk.kiduyutv.util

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Loads one banner network at a time and safely advances after failure or timeout.
 *
 * Priority is fixed: Unity, then AdMob, then Start.io, then InMobi. Feed slots
 * stop before InMobi, which keeps one banner per process.
 */
object BannerFallbackDispatcher {
    private const val TAG = "BannerFallbackDispatcher"
    private const val PROVIDER_TIMEOUT_MS = 5_000L
    // Unity can take up to its 10-second initialization watchdog window before its banner is loadable.
    private const val UNITY_PROVIDER_TIMEOUT_MS = 12_000L
    private const val UNITY_STAGE = 0
    private const val ADMOB_STAGE = 1
    private const val START_IO_STAGE = 2
    private const val INMOBI_STAGE = 3
    private const val COMPLETE_STAGE = 4
    private const val UNITY_LOADED_STAGE = 5
    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeRequests = WeakHashMap<ViewGroup, AtomicInteger>()

    /**
     * [inFeed] marks a slot that appears and disappears as the user scrolls. Such
     * a slot runs every network except InMobi, which holds a single banner per
     * process and would be torn down by the next slot that requested it.
     */
    fun load(
        activity: Activity,
        container: ViewGroup,
        adMobView: AdView,
        onFinished: () -> Unit = {},
        inFeed: Boolean = false
    ) {
        val stage = AtomicInteger(UNITY_STAGE)
        synchronized(activeRequests) {
            activeRequests.put(container, stage)?.set(COMPLETE_STAGE)
        }
        val completionNotified = AtomicBoolean(false)
        var loadAdMobAfterUnity: (() -> Unit)? = null
        var loadStartIoAfterAdMob: (() -> Unit)? = null
        var loadInMobiAfterStartIo: (() -> Unit)? = null

        fun isCurrent(expected: Int): Boolean = synchronized(activeRequests) {
            activeRequests[container] === stage && stage.get() == expected
        }

        fun move(expected: Int, next: Int): Boolean = synchronized(activeRequests) {
            activeRequests[container] === stage && stage.compareAndSet(expected, next)
        }

        fun finish(expected: Int, provider: String, status: String, clearContainer: Boolean = false) {
            if (!move(expected, COMPLETE_STAGE)) return
            synchronized(activeRequests) {
                if (activeRequests[container] === stage) activeRequests.remove(container)
            }
            if (clearContainer) container.removeAllViews()
            AdEventReporter.report("banner", "banner", provider, status)
            if (completionNotified.compareAndSet(false, true)) onFinished()
        }

        fun loadAdMob() {
            if (!isCurrent(ADMOB_STAGE)) return
            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.ADMOB)) {
                Log.i(TAG, "AdMob banner ineligible; advancing to Start.io")
                if (move(ADMOB_STAGE, START_IO_STAGE)) loadStartIoAfterAdMob?.invoke()
                return
            }
            Log.i(TAG, "Banner fallback: AdMob")
            container.removeAllViews()
            adMobView.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    onMain {
                        finish(ADMOB_STAGE, "admob", "loaded")
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    onMain {
                        if (!isCurrent(ADMOB_STAGE)) return@onMain
                        Log.w(TAG, "AdMob banner unavailable: ${error.message}")
                        AdManager.logMetaMediationFailure("banner", error)
                        if (move(ADMOB_STAGE, START_IO_STAGE)) {
                            container.removeAllViews()
                            loadStartIoAfterAdMob?.invoke()
                        }
                    }
                }

                override fun onAdImpression() {
                    AdEventReporter.report("banner", "banner", "admob", "impression")
                }
            }
            container.addView(adMobView)
            AdManager.loadBannerAdView(adMobView) {
                onMain {
                    if (isCurrent(ADMOB_STAGE)) {
                        finish(ADMOB_STAGE, "none", "suppressed_ineligible", clearContainer = true)
                    }
                }
            }
            mainHandler.postDelayed({
                if (isCurrent(ADMOB_STAGE)) {
                    Log.w(TAG, "AdMob banner timed out; trying Start.io")
                    if (move(ADMOB_STAGE, START_IO_STAGE)) {
                        container.removeAllViews()
                        loadStartIoAfterAdMob?.invoke()
                    }
                }
            }, PROVIDER_TIMEOUT_MS)
        }

        fun loadInMobi() {
            if (!isCurrent(INMOBI_STAGE)) return
            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.INMOBI)) {
                finish(INMOBI_STAGE, "none", "disabled", clearContainer = true)
                return
            }
            Log.i(TAG, "Banner fallback: InMobi")
            mainHandler.postDelayed({
                if (isCurrent(INMOBI_STAGE)) {
                    Log.w(TAG, "InMobi banner timed out; no banner provider succeeded")
                    InMobiAdManager.destroyBanner(container)
                    finish(INMOBI_STAGE, "inmobi", "timed_out", clearContainer = true)
                }
            }, PROVIDER_TIMEOUT_MS)
            InMobiAdManager.loadBanner(
                activity = activity,
                container = container,
                onLoaded = { onMain { finish(INMOBI_STAGE, "inmobi", "loaded") } },
                onFailed = {
                    onMain {
                        if (move(INMOBI_STAGE, COMPLETE_STAGE)) {
                            InMobiAdManager.destroyBanner(container)
                            container.removeAllViews()
                            synchronized(activeRequests) {
                                if (activeRequests[container] === stage) activeRequests.remove(container)
                            }
                            AdEventReporter.report("banner", "banner", "inmobi", "failed")
                            if (completionNotified.compareAndSet(false, true)) onFinished()
                        }
                    }
                }
            )
        }

        fun loadStartIo() {
            if (!isCurrent(START_IO_STAGE)) return
            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.START_IO)) {
                if (move(START_IO_STAGE, INMOBI_STAGE)) loadInMobiAfterStartIo?.invoke()
                return
            }
            Log.i(TAG, "Banner fallback: Start.io")
            mainHandler.postDelayed({
                if (move(START_IO_STAGE, INMOBI_STAGE)) {
                    Log.w(TAG, "Start.io banner timed out; advancing to InMobi")
                    container.removeAllViews()
                    loadInMobiAfterStartIo?.invoke()
                }
            }, PROVIDER_TIMEOUT_MS)
            StartAppAdManager.loadBanner(
                activity = activity,
                container = container,
                onLoaded = {
                    onMain { finish(START_IO_STAGE, "startio", "loaded") }
                },
                onFailed = {
                    onMain {
                        if (move(START_IO_STAGE, INMOBI_STAGE)) {
                            container.removeAllViews()
                            loadInMobiAfterStartIo?.invoke()
                        }
                    }
                }
            )
        }

        fun loadUnity() {
            if (!isCurrent(UNITY_STAGE)) return
            if (!AdEligibility.canRequestNetwork(activity, AdsConfigurationManager.Network.UNITY_ADS)) {
                if (move(UNITY_STAGE, ADMOB_STAGE)) loadAdMobAfterUnity?.invoke()
                return
            }
            Log.i(TAG, "Banner fallback: Unity")
            mainHandler.postDelayed({
                if (move(UNITY_STAGE, ADMOB_STAGE)) {
                    Log.w(TAG, "Unity banner timed out; advancing to AdMob")
                    UnityAdManager.destroyBanner(container)
                    container.removeAllViews()
                    loadAdMobAfterUnity?.invoke()
                }
            }, UNITY_PROVIDER_TIMEOUT_MS)
            UnityAdManager.loadBanner(
                activity = activity,
                container = container,
                onFailed = {
                    onMain {
                        if (move(UNITY_STAGE, ADMOB_STAGE)) {
                            UnityAdManager.destroyBanner(container)
                            container.removeAllViews()
                            loadAdMobAfterUnity?.invoke()
                        }
                    }
                },
                onLoaded = {
                    onMain {
                        if (move(UNITY_STAGE, UNITY_LOADED_STAGE)) {
                            AdEventReporter.report("banner", "banner", "unity", "loaded")
                            if (completionNotified.compareAndSet(false, true)) onFinished()
                        }
                    }
                }
            )
        }

        onMain {
            if (!AdEligibility.canRequestAnyNetwork(activity)) {
                finish(UNITY_STAGE, "none", "suppressed_ineligible", clearContainer = true)
                return@onMain
            }
            container.removeAllViews()
            loadAdMobAfterUnity = { loadAdMob() }
            loadStartIoAfterAdMob = { loadStartIo() }
            loadInMobiAfterStartIo = {
                if (inFeed) {
                    finish(INMOBI_STAGE, "none", "exhausted", clearContainer = true)
                } else {
                    loadInMobi()
                }
            }
            loadUnity()
        }
    }

    /** True while a chain is still running for [container]. */
    fun isRunning(container: ViewGroup): Boolean =
        synchronized(activeRequests) { activeRequests.containsKey(container) }

    /** Cancel an outstanding chain when its Compose host leaves the screen. */
    fun cancel(container: ViewGroup) {
        synchronized(activeRequests) {
            activeRequests.remove(container)?.set(COMPLETE_STAGE)
        }
    }

    private fun onMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) action() else mainHandler.post { action() }
    }
}
