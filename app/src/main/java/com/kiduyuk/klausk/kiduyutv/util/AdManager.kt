package com.kiduyuk.klausk.kiduyutv.util

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnAdInspectorClosedListener
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.initialization.AdapterStatus
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.ui.components.BannerAdView
import java.util.Date
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object AdManager {

    private const val TAG = "AdManager"
    @Volatile private var isInitialised = false
    private val isMobileAdsInitializeCalled = AtomicBoolean(false)
    private val initializationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nativeAdLoadScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    @Volatile private var interstitialAd: InterstitialAd? = null
    @Volatile private var isInterstitialLoading = false
    @Volatile private var rewardedAd: RewardedAd? = null
    @Volatile private var isRewardedLoading = false
    @Volatile private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    @Volatile private var isRewardedInterstitialLoading = false
    @Volatile private var appOpenAd: AppOpenAd? = null
    @Volatile private var isAppOpenLoading = false
    @Volatile private var appOpenShowing = false
    @Volatile private var appOpenLoadTime = 0L
    private val pendingInitCallbacks = mutableListOf<() -> Unit>()

    /**
     * Banner load requests that arrived before MobileAds finished initialising.
     * They are replayed from the [MobileAds.initialize] callback.
     */
    private val pendingBannerLoads = mutableListOf<() -> Unit>()

    /**
     * MobileAds.initialize is not guaranteed to call back. On some TV images and on
     * devices where Play Services is missing or disabled the completion lambda never
     * fires, which would leave the splash waiting on this forever. This bounds it.
     */
    private const val INIT_TIMEOUT_MS = 10_000L
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var initWatchdog: Runnable? = null

    /**
     * Observable init state. Ad placements key their load attempt on this so a
     * screen that composed before the SDK came up retries once it does, instead
     * of staying empty until the user navigates away and back.
     */
    private val _isInitialisedState = MutableStateFlow(false)
    val isInitialisedState: StateFlow<Boolean> = _isInitialisedState.asStateFlow()

    // ── Initialisation ────────────────────────────────────────────────────

    /**
     * Initialise the Mobile Ads SDK when UMP and app settings allow requests.
     * Safe to call multiple times — subsequent calls are no-ops.
     * Respects the ads disabled setting from SettingsManager.
     */
    fun init(context: Context) {
        initAndAwait(context) { /* fire and forget */ }
    }

    /**
     * Initialise the Mobile Ads SDK and invoke [onReady] only after the SDK
     * has finished initialising. Safe to call multiple times — subsequent
     * calls are no-ops and [onReady] fires immediately if already initialised.
     *
     * If ads are disabled / consent unavailable, [onReady] still fires so
     * callers (e.g. the splash screen) can proceed without blocking the
     * user indefinitely.
     */
    fun initAndAwait(context: Context, onReady: () -> Unit) {
        if (!shouldShowAds(context)) {
            // Park the request rather than abandoning it. Consent can still resolve
            // later — the privacy options form, a restored network, or the next
            // process foreground — and retryInitIfEligible will pick it up from
            // there. onReady still runs now so the splash is never blocked.
            Log.i(TAG, "Ads not eligible yet - deferring initialization until consent resolves")
            onReady()
            return
        }

        var runCallbackNow = false
        var shouldStartInitialization = false
        synchronized(this) {
            if (isInitialised) {
                runCallbackNow = true
            } else {
                pendingInitCallbacks.add(onReady)
                shouldStartInitialization = !isMobileAdsInitializeCalled.getAndSet(true)
            }
        }

        if (runCallbackNow) {
            onReady()
            return
        }

        if (!shouldStartInitialization) {
            return
        }

        Log.d(TAG, "Google Mobile Ads SDK Version: ${MobileAds.getVersion()}")
        if (BuildConfig.DEBUG) {
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder()
                    .setTestDeviceIds(listOf(AdRequest.DEVICE_ID_EMULATOR))
                    .build()
            )
        }

        scheduleInitWatchdog()

        val applicationContext = context.applicationContext
        initializationScope.launch {
            try {
                // The Google samples initialize on a worker thread, then load ads
                // on the main thread after initialization completes.
                MobileAds.initialize(applicationContext) { initStatus ->
                    mainHandler.post {
                        completeInitialization(applicationContext, initStatus)
                    }
                }
            } catch (error: Exception) {
                mainHandler.post {
                    val callbacks = synchronized(this@AdManager) {
                        if (isInitialised) return@post
                        isMobileAdsInitializeCalled.set(false)
                        initWatchdog?.let(mainHandler::removeCallbacks)
                        initWatchdog = null
                        pendingInitCallbacks.toList().also { pendingInitCallbacks.clear() }
                    }
                    Log.e(TAG, "MobileAds initialization failed", error)
                    callbacks.forEach { it.invoke() }
                }
            }
        }
    }

    private fun completeInitialization(
        context: Context,
        initStatus: com.google.android.gms.ads.initialization.InitializationStatus
    ) {
        val callbacks = synchronized(this) {
            if (isInitialised) return
            isInitialised = true
            _isInitialisedState.value = true
            pendingInitCallbacks.toList().also { pendingInitCallbacks.clear() }
        }
        initWatchdog?.let(mainHandler::removeCallbacks)
        initWatchdog = null

        val statuses = initStatus.adapterStatusMap.entries
            .joinToString { "${it.key}: ${it.value.initializationState}" }
        Log.i(TAG, "MobileAds initialised — $statuses")
        Toast.makeText(context.applicationContext, context.getString(R.string.admanager_admob_initialized_successfully), Toast.LENGTH_LONG).show()
        val metaStatus = initStatus.adapterStatusMap.entries.firstOrNull { entry ->
            entry.key.contains("facebook", ignoreCase = true) ||
                entry.key.contains("audience", ignoreCase = true)
        }
        if (metaStatus == null) {
            Log.w(
                TAG,
                "Meta Audience Network adapter was not reported by Mobile Ads; " +
                    "check the adapter dependency and AdMob mediation configuration"
            )
        } else {
            Log.i(
                TAG,
                "Meta Audience Network adapter: ${metaStatus.value.initializationState} " +
                    "(${metaStatus.value.description})"
            )
            if (metaStatus.value.initializationState == AdapterStatus.State.READY) {
                Toast.makeText(
                    context.applicationContext,
                    "Meta Audience Network initialized successfully",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        preloadInterstitial(context)
        preloadRewarded(context)
        preloadRewardedInterstitial(context)
        preloadAppOpen(context)

        val queuedBannerLoads = synchronized(this) {
            pendingBannerLoads.toList().also { pendingBannerLoads.clear() }
        }
        if (queuedBannerLoads.isNotEmpty()) {
            Log.i(TAG, "Replaying ${queuedBannerLoads.size} queued banner load(s) after init")
            queuedBannerLoads.forEach { it.invoke() }
        }
        callbacks.forEach { it.invoke() }
    }

    /**
     * Releases anything waiting on [MobileAds.initialize] if it never calls back,
     * and clears the in-flight latch so a later [retryInitIfEligible] can make a
     * genuine second attempt. Deliberately does NOT mark the SDK initialised:
     * ad loads must keep refusing until initialize really completes.
     */
    private fun scheduleInitWatchdog() {
        // Only one watchdog may be outstanding. A retry can arrive while an
        // earlier initialize is still in flight; two watchdogs would race and
        // the second could clear the latch under a live attempt.
        initWatchdog?.let(mainHandler::removeCallbacks)
        val watchdog = Runnable {
            val drained: List<() -> Unit>
            synchronized(this) {
                if (isInitialised) return@Runnable
                isMobileAdsInitializeCalled.set(false)
                initWatchdog = null
                drained = pendingInitCallbacks.toList().also { pendingInitCallbacks.clear() }
            }
            Log.w(
                TAG,
                "MobileAds.initialize did not complete within ${INIT_TIMEOUT_MS}ms; " +
                    "releasing waiters and allowing a later retry"
            )
            drained.forEach { it.invoke() }
        }
        initWatchdog = watchdog
        mainHandler.postDelayed(watchdog, INIT_TIMEOUT_MS)
    }

    /**
     * Re-checks eligibility and initialises the SDK if ads were previously
     * suppressed, so a request blocked at splash is not lost for the rest of the
     * process. Called on every process foreground and after the UMP privacy
     * options form completes. Safe to call often; a no-op once initialised.
     */
    fun retryInitIfEligible(context: Context) {
        if (isInitialised) return
        if (!shouldShowAds(context)) return
        Log.i(TAG, "Ads are now eligible; retrying MobileAds initialization")
        initAndAwait(context) { }
    }

    /**
     * Opens Google Mobile Ads Ad Inspector for debugging ad requests.
     */
    fun openAdInspector(
        context: Context,
        listener: OnAdInspectorClosedListener? = null
    ) {
        MobileAds.openAdInspector(context) { error ->
            if (error != null) {
                Log.e(TAG, "Ad Inspector error: ${error.message}")
            }
            listener?.onAdInspectorClosed(error)
        }
    }

    /**
     * Check if ads should be shown based on user settings and consent state.
     *
     * Eligibility is shared by every SDK wrapper and fails closed until UMP
     * completes. A publisher configuration error must be fixed in the
     * console; it is not consent to request ads.
     */
    private fun shouldShowAds(context: Context): Boolean =
        AdEligibility.canRequestNetwork(context, AdsConfigurationManager.Network.ADMOB)

    // ── Interstitial ──────────────────────────────────────────────────────

    /**
     * Pre-loads an interstitial ad in the background so it is ready to show
     * without delay when needed.
     * Respects the ads disabled setting from SettingsManager.
     */
    fun preloadInterstitial(context: Context) {
        if (!isInitialised) return
        if (interstitialAd != null || isInterstitialLoading) return
        if (!shouldShowAds(context)) {
            Log.i(TAG, "Ads disabled - skipping interstitial preload")
            return
        }
        isInterstitialLoading = true
        val unitId = if (BuildConfig.FLAVOR == "tv")
            AdUnitIds.TV_INTERSTITIAL
        else
            AdUnitIds.PHONE_INTERSTITIAL

        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(context, unitId, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitialAd = ad
                isInterstitialLoading = false
                Log.i(TAG, "Interstitial loaded")
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitialAd = null
                isInterstitialLoading = false
                Log.w(TAG, "Interstitial failed to load: ${error.message}")
                logMetaMediationFailure("interstitial", error)
            }
        })
    }

    /**
     * Shows the pre-loaded interstitial if available, then immediately
     * pre-loads the next one. Calls [onDismissed] when the ad closes
     * (or immediately if no ad is ready).
     * Respects the ads disabled setting from SettingsManager.
     */
    fun showInterstitial(activity: Activity, onDismissed: () -> Unit = {}) {
        if (!shouldShowAds(activity)) {
            Log.i(TAG, "Ads disabled - skipping interstitial show")
            onDismissed()
            return
        }
        if (!FullscreenAdPolicy.canShowInterstitial(activity)) {
            Log.i(TAG, "Interstitial skipped - too soon since last show")
            onDismissed()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            Log.i(TAG, "No interstitial ready — proceeding without ad")
            onDismissed()
            preloadInterstitial(activity)
            return
        }
        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                FullscreenAdPolicy.recordFullscreenShown(activity)
                Log.i(TAG, "Interstitial shown")
            }

            override fun onAdImpression() {
                Log.i(TAG, "Interstitial impression")
            }

            override fun onAdClicked() {
                Log.i(TAG, "Interstitial clicked")
            }

            override fun onAdDismissedFullScreenContent() {
                Log.i(TAG, "Interstitial dismissed")
                interstitialAd = null
                preloadInterstitial(activity)
                onDismissed()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "Interstitial failed to show: ${error.message}")
                interstitialAd = null
                preloadInterstitial(activity)
                onDismissed()
            }
        }
        try {
            ad.show(activity)
        } catch (error: Exception) {
            // The SDK can throw before FullScreenContentCallback is invoked.
            // Complete the request so fallback dispatchers can release
            // FullscreenAdPolicy's in-process request guard.
            Log.e(TAG, "Interstitial show threw before callback", error)
            interstitialAd = null
            preloadInterstitial(activity)
            onDismissed()
        }
    }

    // ── Rewarded ──────────────────────────────────────────────────────────

    /**
     * Pre-loads a rewarded ad in the background.
     * Respects the ads disabled setting from SettingsManager.
     */
    fun preloadRewarded(context: Context) {
        if (!isInitialised) return
        if (rewardedAd != null || isRewardedLoading) return
        if (!shouldShowAds(context)) {
            Log.i(TAG, "Ads disabled - skipping rewarded preload")
            return
        }
        isRewardedLoading = true
        val adRequest = AdRequest.Builder().build()
        val unitId = if (BuildConfig.FLAVOR == "tv") {
            AdUnitIds.TV_REWARDED
        } else {
            AdUnitIds.PHONE_REWARDED
        }
        RewardedAd.load(context, unitId, adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isRewardedLoading = false
                    Log.i(TAG, "Rewarded ad loaded")
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    isRewardedLoading = false
                    Log.w(TAG, "Rewarded ad failed: ${error.message}")
                    logMetaMediationFailure("rewarded", error)
                }
            })
    }

    /**
     * Shows a rewarded ad. [onRewarded] is only called when the user
     * earns the reward (watched the full ad). [onDismissed] always fires.
     * Respects the ads disabled setting from SettingsManager.
     */
    fun showRewarded(
        activity: Activity,
        onRewarded: () -> Unit = {},
        onDismissed: () -> Unit = {}
    ) {
        if (!shouldShowAds(activity)) {
            Log.i(TAG, "Ads disabled - skipping rewarded show")
            onDismissed()
            return
        }
        if (!FullscreenAdPolicy.canShowFullscreen(activity)) {
            Log.i(TAG, "Rewarded ad skipped - fullscreen cooldown is active")
            onDismissed()
            return
        }
        val ad = rewardedAd
        if (ad == null) {
            Log.i(TAG, "No rewarded ad ready")
            onDismissed()
            preloadRewarded(activity)
            return
        }
        rewardedAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                FullscreenAdPolicy.recordFullscreenShown(activity)
                Log.i(TAG, "Rewarded ad shown")
            }

            override fun onAdImpression() {
                Log.i(TAG, "Rewarded ad impression")
            }

            override fun onAdClicked() {
                Log.i(TAG, "Rewarded ad clicked")
            }

            override fun onAdDismissedFullScreenContent() {
                Log.i(TAG, "Rewarded ad dismissed")
                rewardedAd = null
                preloadRewarded(activity)
                onDismissed()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "Rewarded ad failed to show: ${error.message}")
                rewardedAd = null
                preloadRewarded(activity)
                onDismissed()
            }
        }
        try {
            ad.show(activity) { rewardItem ->
                Log.i(TAG, "User rewarded: ${rewardItem.amount} ${rewardItem.type}")
                onRewarded()
            }
        } catch (error: Exception) {
            Log.e(TAG, "Rewarded ad show threw before callback", error)
            rewardedAd = null
            preloadRewarded(activity)
            onDismissed()
        }
    }

    val isInterstitialReady: Boolean get() = interstitialAd != null
    val isRewardedReady: Boolean get() = rewardedAd != null
    val isRewardedInterstitialReady: Boolean get() = rewardedInterstitialAd != null
    val isAppOpenShowing: Boolean get() = appOpenShowing
    val isAppOpenReady: Boolean
        get() = appOpenAd != null && wasAppOpenLoadTimeLessThanNHoursAgo(4)

    // ── Rewarded Interstitial ─────────────────────────────────────────────

    fun preloadRewardedInterstitial(context: Context) {
        if (!isInitialised) return
        if (isRewardedInterstitialLoading || rewardedInterstitialAd != null) return
        if (!shouldShowAds(context)) {
            Log.i(TAG, "Ads disabled - skipping rewarded interstitial preload")
            return
        }

        isRewardedInterstitialLoading = true
        val unitId = if (BuildConfig.FLAVOR == "tv") {
            AdUnitIds.TV_REWARDED_INTERSTITIAL
        } else {
            AdUnitIds.PHONE_REWARDED_INTERSTITIAL
        }

        RewardedInterstitialAd.load(
            context,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    rewardedInterstitialAd = ad
                    isRewardedInterstitialLoading = false
                    Log.i(TAG, "Rewarded interstitial loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedInterstitialAd = null
                    isRewardedInterstitialLoading = false
                    Log.w(TAG, "Rewarded interstitial failed to load: ${error.message}")
                    logMetaMediationFailure("rewarded interstitial", error)
                }
            }
        )
    }

    fun showRewardedInterstitial(
        activity: Activity,
        onRewarded: () -> Unit = {},
        onDismissed: () -> Unit = {}
    ) {
        if (!shouldShowAds(activity)) {
            Log.i(TAG, "Ads disabled - skipping rewarded interstitial show")
            onDismissed()
            return
        }
        if (!FullscreenAdPolicy.canShowFullscreen(activity)) {
            Log.i(TAG, "Rewarded interstitial skipped - fullscreen cooldown is active")
            onDismissed()
            return
        }

        val ad = rewardedInterstitialAd
        if (ad == null) {
            Log.i(TAG, "No rewarded interstitial ready")
            onDismissed()
            preloadRewardedInterstitial(activity)
            return
        }

        rewardedInterstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.i(TAG, "Rewarded interstitial dismissed")
                rewardedInterstitialAd = null
                preloadRewardedInterstitial(activity)
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "Rewarded interstitial failed to show: ${error.message}")
                rewardedInterstitialAd = null
                preloadRewardedInterstitial(activity)
                onDismissed()
            }

            override fun onAdShowedFullScreenContent() {
                FullscreenAdPolicy.recordFullscreenShown(activity)
                Log.i(TAG, "Rewarded interstitial shown")
            }

            override fun onAdImpression() {
                Log.i(TAG, "Rewarded interstitial impression")
            }

            override fun onAdClicked() {
                Log.i(TAG, "Rewarded interstitial clicked")
            }
        }

        try {
            ad.show(activity) { rewardItem ->
                Log.i(TAG, "Rewarded interstitial reward: ${rewardItem.amount} ${rewardItem.type}")
                onRewarded()
            }
        } catch (error: Exception) {
            Log.e(TAG, "Rewarded interstitial show threw before callback", error)
            rewardedInterstitialAd = null
            preloadRewardedInterstitial(activity)
            onDismissed()
        }
    }

    // ── App Open ──────────────────────────────────────────────────────────

    fun preloadAppOpen(context: Context) {
        if (!isInitialised) return
        if (isAppOpenLoading || isAppOpenAdAvailable()) return
        if (!shouldShowAds(context)) {
            Log.i(TAG, "Ads disabled - skipping app open preload")
            return
        }

        isAppOpenLoading = true
        val unitId = if (BuildConfig.FLAVOR == "tv") {
            AdUnitIds.TV_APP_OPEN
        } else {
            AdUnitIds.PHONE_APP_OPEN
        }

        AppOpenAd.load(
            context,
            unitId,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    isAppOpenLoading = false
                    appOpenLoadTime = Date().time
                    Log.i(TAG, "App open ad loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    appOpenAd = null
                    isAppOpenLoading = false
                    Log.w(TAG, "App open ad failed to load: ${error.message}")
                    logMetaMediationFailure("app open", error)
                }
            }
        )
    }

    fun showAppOpenIfAvailable(
        activity: Activity,
        onShowAdComplete: () -> Unit = {}
    ) {
        if (!shouldShowAds(activity)) {
            onShowAdComplete()
            return
        }

        if (appOpenShowing) {
            Log.i(TAG, "App open ad is already showing")
            onShowAdComplete()
            return
        }

        val ad = appOpenAd
        if (ad == null || !isAppOpenAdAvailable()) {
            Log.i(TAG, "App open ad is not ready")
            onShowAdComplete()
            preloadAppOpen(activity)
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                appOpenShowing = false
                Log.i(TAG, "App open ad dismissed")
                onShowAdComplete()
                preloadAppOpen(activity)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                appOpenAd = null
                appOpenShowing = false
                Log.w(TAG, "App open ad failed to show: ${error.message}")
                onShowAdComplete()
                preloadAppOpen(activity)
            }

            override fun onAdShowedFullScreenContent() {
                FullscreenAdPolicy.recordFullscreenShown(activity)
                Log.i(TAG, "App open ad shown")
            }

            override fun onAdImpression() {
                Log.i(TAG, "App open ad impression")
            }

            override fun onAdClicked() {
                Log.i(TAG, "App open ad clicked")
            }
        }

        appOpenShowing = true
        appOpenAd = null
        try {
            ad.show(activity)
        } catch (error: Exception) {
            Log.e(TAG, "App open ad show threw before callback", error)
            appOpenShowing = false
            onShowAdComplete()
            preloadAppOpen(activity)
        }
    }

    private fun isAppOpenAdAvailable(): Boolean {
        return appOpenAd != null && wasAppOpenLoadTimeLessThanNHoursAgo(4)
    }

    private fun wasAppOpenLoadTimeLessThanNHoursAgo(numHours: Long): Boolean {
        val dateDifference = Date().time - appOpenLoadTime
        val millisecondsPerHour = 3_600_000L
        return dateDifference >= 0L && dateDifference < millisecondsPerHour * numHours
    }

    // ── Native Advanced ───────────────────────────────────────────────────

    fun loadNativeAd(
        context: Context,
        startMuted: Boolean = true,
        onLoaded: (NativeAd) -> Unit,
        onFailed: (LoadAdError) -> Unit = {}
    ) {
        if (!isInitialised) {
            Log.i(TAG, "AdMob not initialised yet - skipping native ad load")
            return
        }
        if (!shouldShowAds(context)) {
            Log.i(TAG, "Ads disabled - skipping native ad load")
            return
        }

        val unitId = if (BuildConfig.FLAVOR == "tv") {
            AdUnitIds.TV_NATIVE
        } else {
            AdUnitIds.PHONE_NATIVE
        }

        nativeAdLoadScope.launch {
            val adLoader = AdLoader.Builder(context, unitId)
                .forNativeAd { nativeAd ->
                    Log.i(TAG, "Native ad loaded")
                    onLoaded(nativeAd)
                }
                .withNativeAdOptions(
                    NativeAdOptions.Builder()
                        .setVideoOptions(VideoOptions.Builder().setStartMuted(startMuted).build())
                        .build()
                )
                .withAdListener(
                    object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            Log.w(TAG, "Native ad failed to load: ${error.message}")
                            logMetaMediationFailure("native", error)
                            onFailed(error)
                        }

                        override fun onAdImpression() {
                            Log.i(TAG, "Native ad impression")
                        }

                        override fun onAdClicked() {
                            Log.i(TAG, "Native ad clicked")
                        }
                    }
                )
                .build()

            adLoader.loadAd(AdRequest.Builder().build())
        }
    }

    /** Logs Meta's underlying mediation error without exposing request identifiers. */
    fun logMetaMediationFailure(format: String, error: LoadAdError) {
        val metaResponses = error.responseInfo?.adapterResponses.orEmpty().filter { response ->
            response.adapterClassName.contains("facebook", ignoreCase = true) ||
                response.adapterClassName.contains("audience", ignoreCase = true)
        }
        metaResponses.forEach { response ->
            val adapterError = response.adError
            Log.w(
                TAG,
                "Meta $format response: adapter=${response.adapterClassName}, " +
                    "latencyMs=${response.latencyMillis}, error=${adapterError?.code}, " +
                    "message=${adapterError?.message ?: "none"}"
            )
        }
    }

    // ── Banner (AdMob) ────────────────────────────────────────────────────

    /**
     * Loads a banner ad using BannerAdView Composable into the supplied [container].
     * The caller is responsible for placing the container in the layout.
     * No-op if ads are disabled by the user.
     */
    fun loadBanner(activity: Activity, container: ViewGroup) {
        if (!shouldShowAds(activity)) {
            Log.i(TAG, "Ads disabled - skipping banner")
            return
        }
        val doLoad = {
            try {
                container.removeAllViews()
                val composeView = ComposeView(activity).apply {
                    setContent {
                        BannerAdView()
                    }
                }
                container.addView(composeView)
                Log.i(TAG, "Banner ad loading")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load banner ad", e)
            }
            Unit  // Explicitly return Unit
        }
        runWhenInitialized(doLoad)
    }

    /**
     * Loads a prepared AdView only after Mobile Ads and mediation adapters are
     * initialized. A disposed banner is ignored when a queued request is replayed.
     *
     * [onSkipped] fires when the request cannot run any more, so the caller can
     * advance its fallback chain instead of leaving an empty slot. That includes
     * the case where the AdView lost its parent while this request was queued
     * behind initialisation.
     */
    fun loadBannerAdView(adView: AdView, onSkipped: () -> Unit = {}) {
        if (!shouldShowAds(adView.context)) {
            Log.i(TAG, "Ads disabled - skipping AdMob banner request")
            mainHandler.post { onSkipped() }
            return
        }
        runWhenInitialized {
            if (!shouldShowAds(adView.context) || adView.parent == null) {
                Log.i(TAG, "AdMob banner request skipped - host no longer available")
                onSkipped()
                return@runWhenInitialized
            }
            adView.loadAd(AdRequest.Builder().build())
        }
    }

    private fun runWhenInitialized(action: () -> Unit) {
        val runNow = synchronized(this) {
            if (isInitialised) {
                true
            } else {
                pendingBannerLoads.add(action)
                false
            }
        }
        if (runNow) {
            action()
        } else {
            Log.i(TAG, "AdMob not initialised yet - queuing banner load")
        }
    }
}
