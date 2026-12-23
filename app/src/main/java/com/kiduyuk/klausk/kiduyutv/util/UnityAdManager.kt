package com.kiduyuk.klausk.kiduyutv.util

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.ViewGroup
import android.widget.Toast
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.unity3d.ads.AdExpiredListener
import com.unity3d.ads.BannerAd
import com.unity3d.ads.BannerConfiguration
import com.unity3d.ads.BannerShowListener
import com.unity3d.ads.BannerSize
import com.unity3d.ads.InitializationConfiguration
import com.unity3d.ads.InitializationListener
import com.unity3d.ads.InterstitialAd
import com.unity3d.ads.InterstitialShowListener
import com.unity3d.ads.LoadConfiguration
import com.unity3d.ads.LoadListener
import com.unity3d.ads.RewardedAd
import com.unity3d.ads.RewardedShowListener
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAdsError
import com.unity3d.ads.UnityAdsExperimental
import com.unity3d.ads.UnityAds
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Unity Ads Manager — singleton.
 *
 * Handles banner, interstitial, and rewarded video ads from Unity Ads.
 * Safe to call even if the SDK failed to initialise: methods no-op and
 * invoke callbacks so the app flow continues.
 *
 * Full-screen displays use [FullscreenAdPolicy]'s two-minute cooldown by default;
 * specific flows may explicitly bypass it for a show request.
 */
@OptIn(UnityAdsExperimental::class)
object UnityAdManager {

    private const val TAG = "UnityAdManager"
    private const val INITIALIZATION_TIMEOUT_MS = 10_000L
    // Allow the banner request to survive the full Unity initialization watchdog window.
    private const val BANNER_INITIALIZATION_TIMEOUT_MS = INITIALIZATION_TIMEOUT_MS + 1_000L
    private const val INITIALIZATION_RETRY_DELAY_MS = 15_000L
    private val mainHandler = Handler(Looper.getMainLooper())

    private val gameId: String
        get() = BuildConfig.UNITY_ADS_GAME_ID
    private val testMode: Boolean
        get() = BuildConfig.UNITY_ADS_TEST_MODE
    private val rewardedPlacementId: String
        get() = BuildConfig.UNITY_ADS_REWARDED_ID
    private val interstitialPlacementId: String
        get() = BuildConfig.UNITY_ADS_INTERSTITIAL_ID
    private val bannerPlacementId: String
        get() = BuildConfig.UNITY_ADS_BANNER_ID

    private val initializationInProgress = AtomicBoolean(false)
    private val initializationRetryScheduled = AtomicBoolean(false)
    private val initializationAttempt = AtomicInteger(0)
    private val interstitialLoadInProgress = AtomicBoolean(false)
    private val rewardedLoadInProgress = AtomicBoolean(false)
    private val interstitialShowing = AtomicBoolean(false)
    private val rewardedShowing = AtomicBoolean(false)
    // One entry per host. Several banner hosts can be alive at once (the
    // persistent bar plus in-feed slots), and a request or teardown for one host
    // must not cancel or remove another host's banner.
    private val bannerGenerations = WeakHashMap<ViewGroup, AtomicInteger>()
    private val currentBanners = WeakHashMap<ViewGroup, BannerAd>()

    @Volatile
    var isInitialised = false
        private set

    @Volatile
    private var interstitialAd: InterstitialAd? = null

    @Volatile
    private var rewardedAd: RewardedAd? = null

    val isInterstitialReady: Boolean
        get() = interstitialAd != null

    val isRewardedReady: Boolean
        get() = rewardedAd != null

    private fun shouldShowAds(context: Context): Boolean =
        AdEligibility.canRequestNetwork(context, AdsConfigurationManager.Network.UNITY_ADS)

    /**
     * Pushes UMP's privacy state into Unity Ads' own consent flags.
     *
     * Unity Ads 4.21 has no consent-mode object. It exposes three properties on
     * its [UnityAds] object and separately forwards the TC string, which only
     * exists when UMP ran. Without them Unity has no local consent signal at all
     * on a device where the UMP form never ran.
     */
    fun applyConsent(context: Context) {
        runCatching {
            val signals = ConsentManager.unityConsentSignals(context)
            UnityAds.userConsent = signals.userConsent
            UnityAds.nonBehavioral = signals.nonBehavioral
            UnityAds.userOptOut = signals.userOptOut
            Log.i(
                TAG,
                "Unity consent applied: userConsent=${signals.userConsent} " +
                    "nonBehavioral=${signals.nonBehavioral} userOptOut=${signals.userOptOut}"
            )
        }.onFailure { error ->
            Log.w(TAG, "Unable to apply Unity consent signals", error)
        }
    }

    private fun scheduleInitializationRetry(context: Context, reason: String) {
        if (!initializationRetryScheduled.compareAndSet(false, true)) return
        Log.w(TAG, "Scheduling Unity Ads initialization retry in ${INITIALIZATION_RETRY_DELAY_MS}ms: $reason")
        mainHandler.postDelayed({
            initializationRetryScheduled.set(false)
            preloadAds(context.applicationContext)
        }, INITIALIZATION_RETRY_DELAY_MS)
    }

    private fun clearFailedInitializationState() {
        isInitialised = false
        interstitialAd = null
        rewardedAd = null
    }

    /**
     * Initialize and pre-load Unity Ads after the app's consent flow completes.
     */
    fun preloadAds(context: Context) {
        if (!shouldShowAds(context)) {
            Log.i(TAG, "Ads disabled - skipping Unity preload")
            return
        }
        try {
            // Consent must reach the SDK before the first request, and again
            // whenever the privacy options form changes it mid-process.
            applyConsent(context)
            if (isInitialised) {
                initializationInProgress.set(false)
                loadFullscreenPlacements()
                return
            }

            if (gameId.isBlank()) {
                Log.w(TAG, "Unity game id missing - skipping preload")
                return
            }

            if (!initializationInProgress.compareAndSet(false, true)) {
                Log.d(TAG, "Unity Ads initialization already in progress")
                return
            }

            val attempt = initializationAttempt.incrementAndGet()
            val watchdog = Runnable {
                if (!initializationAttempt.compareAndSet(attempt, attempt + 1)) return@Runnable
                initializationInProgress.set(false)
                clearFailedInitializationState()
                Log.w(TAG, "Unity Ads initialization timed out")
                scheduleInitializationRetry(context.applicationContext, "initialization timeout")
            }
            mainHandler.postDelayed(watchdog, INITIALIZATION_TIMEOUT_MS)

            val configuration = InitializationConfiguration.Builder(gameId)
                .withTestMode(testMode)
                .build()
            UnityAds.initialize(configuration, InitializationListener { error ->
                mainHandler.removeCallbacks(watchdog)
                if (!initializationAttempt.compareAndSet(attempt, attempt + 1)) {
                    Log.w(TAG, "Ignoring stale Unity Ads initialization callback")
                    return@InitializationListener
                }
                if (error == null) {
                    initializationInProgress.set(false)
                    isInitialised = true
                    Log.i(TAG, "Unity Ads initialized")
                    mainHandler.post {
                        Toast.makeText(
                            context.applicationContext,
                            "Unity Ads initialized successfully",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    loadFullscreenPlacements()
                } else {
                    initializationInProgress.set(false)
                    clearFailedInitializationState()
                    Log.w(TAG, "Unity initialization failed: $error")
                    scheduleInitializationRetry(
                        context.applicationContext,
                        "initialization failed: $error"
                    )
                }
            })
            Log.i(TAG, "Unity Ads initialization requested")
        } catch (e: Exception) {
            initializationAttempt.incrementAndGet()
            initializationInProgress.set(false)
            clearFailedInitializationState()
            Log.e(TAG, "Unity preload failed", e)
            scheduleInitializationRetry(context.applicationContext, "initialization exception")
        }
    }

    private fun loadFullscreenPlacements() {
        requestInterstitial()
        requestRewarded()
        Log.i(TAG, "Unity ad preload requested")
    }

    private fun requestInterstitial() {
        if (!isInitialised || interstitialShowing.get() || interstitialAd != null ||
            !interstitialLoadInProgress.compareAndSet(false, true)
        ) return
        try {
            val config = LoadConfiguration.Builder(interstitialPlacementId).build()
            InterstitialAd.load(config, object : LoadListener<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd?, error: UnityAdsError?) {
                    interstitialLoadInProgress.set(false)
                    if (ad == null) {
                        Log.w(TAG, "Unity interstitial failed to load: $error")
                        return
                    }
                    interstitialAd = ad
                    ad.onAdExpired = AdExpiredListener {
                        if (interstitialAd === ad) {
                            interstitialAd = null
                            Log.i(TAG, "Unity interstitial expired; reloading")
                            requestInterstitial()
                        }
                    }
                    Log.i(TAG, "Unity interstitial loaded")
                }
            })
        } catch (e: Exception) {
            interstitialLoadInProgress.set(false)
            Log.w(TAG, "Unable to request Unity interstitial", e)
        }
    }

    private fun requestRewarded() {
        if (!isInitialised || rewardedShowing.get() || rewardedAd != null ||
            !rewardedLoadInProgress.compareAndSet(false, true)
        ) return
        try {
            val config = LoadConfiguration.Builder(rewardedPlacementId).build()
            RewardedAd.load(config, object : LoadListener<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd?, error: UnityAdsError?) {
                    rewardedLoadInProgress.set(false)
                    if (ad == null) {
                        Log.w(TAG, "Unity rewarded ad failed to load: $error")
                        return
                    }
                    rewardedAd = ad
                    ad.onAdExpired = AdExpiredListener {
                        if (rewardedAd === ad) {
                            rewardedAd = null
                            Log.i(TAG, "Unity rewarded ad expired; reloading")
                            requestRewarded()
                        }
                    }
                    Log.i(TAG, "Unity rewarded ad loaded")
                }
            })
        } catch (e: Exception) {
            rewardedLoadInProgress.set(false)
            Log.w(TAG, "Unable to request Unity rewarded ad", e)
        }
    }

    // ── Banner ────────────────────────────────────────────────────────────

    /**
     * Loads a Unity banner into the supplied [container].
     */
    fun loadBanner(
        activity: Activity,
        container: ViewGroup,
        onFailed: () -> Unit = {},
        onLoaded: () -> Unit = {}
    ) {
        if (!shouldShowAds(activity)) {
            runOnMain {
                container.removeAllViews()
                onFailed()
            }
            return
        }

        val generation = nextBannerGeneration(container)
        runOnMain {
            if (!isBannerCurrent(container, generation)) return@runOnMain
            clearBanner(container)
            container.removeAllViews()

            if (isInitialised) {
                loadBannerNow(activity, container, onFailed, onLoaded, generation)
                return@runOnMain
            }

            Log.i(TAG, "Unity SDK is initializing; waiting for initialization before banner fallback")
            preloadAds(activity)
            val deadline = SystemClock.uptimeMillis() + BANNER_INITIALIZATION_TIMEOUT_MS
            val waitForInitialization = object : Runnable {
                override fun run() {
                    if (!isBannerCurrent(container, generation)) return
                    if (!shouldShowAds(activity)) {
                        failPendingBanner(container, onFailed, generation)
                        return
                    }
                    if (isInitialised) {
                        loadBannerNow(activity, container, onFailed, onLoaded, generation)
                        return
                    }
                    if (SystemClock.uptimeMillis() >= deadline) {
                        Log.w(TAG, "Unity initialization timed out for banner; advancing fallback")
                        failPendingBanner(container, onFailed, generation)
                        return
                    }
                    mainHandler.postDelayed(this, 100L)
                }
            }
            mainHandler.post(waitForInitialization)
        }
    }

    private fun loadBannerNow(
        activity: Activity,
        container: ViewGroup,
        onFailed: () -> Unit,
        onLoaded: () -> Unit,
        generation: Int
    ) {
        if (!isBannerCurrent(container, generation)) return
        val fallbackStarted = AtomicBoolean(false)
        fun failBanner(stage: String, error: UnityAdsError? = null) {
            runOnMain {
                // A callback from an old request must not remove or replace a newer
                // banner, and each current request advances fallback at most once.
                if (!isBannerCurrent(container, generation) ||
                    !fallbackStarted.compareAndSet(false, true)
                ) return@runOnMain
                Log.w(TAG, "Unity banner $stage: $error")
                clearBanner(container)
                container.removeAllViews()
                onFailed()
            }
        }

        try {
            val showListener = object : BannerShowListener {
                override fun onImpression(ad: BannerAd) {
                    Log.i(TAG, "Unity banner impression")
                }

                override fun onClicked(ad: BannerAd) {
                    Log.i(TAG, "Unity banner clicked")
                }

                override fun onFailedToShow(ad: BannerAd, error: UnityAdsError) {
                    failBanner("failed to show", error)
                }
            }
            val config = BannerConfiguration.Builder(
                bannerPlacementId,
                BannerSize(320, 50),
                showListener
            ).build()
            BannerAd.load(config, object : LoadListener<BannerAd> {
                override fun onAdLoaded(ad: BannerAd?, error: UnityAdsError?) {
                    if (error != null || ad == null) {
                        failBanner("failed to load", error)
                        return
                    }
                    val adView = ad.view
                    if (adView == null) {
                        failBanner("loaded without a view")
                        return
                    }
                    mainHandler.post {
                        if (!isBannerCurrent(container, generation)) {
                            (adView.parent as? ViewGroup)?.removeView(adView)
                            return@post
                        }
                        if (!shouldShowAds(activity)) {
                            failBanner("request no longer eligible")
                            return@post
                        }
                        clearBanner(container)
                        (adView.parent as? ViewGroup)?.removeView(adView)
                        container.removeAllViews()
                        synchronized(currentBanners) { currentBanners[container] = ad }
                        container.addView(
                            adView,
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                        )
                        Log.i(TAG, "Unity banner loaded")
                        onLoaded()
                    }
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load Unity banner", e)
            failBanner("request threw")
        }
    }

    private fun failPendingBanner(
        container: ViewGroup,
        onFailed: () -> Unit,
        generation: Int
    ) {
        if (!isBannerCurrent(container, generation)) return
        container.removeAllViews()
        onFailed()
    }

    private fun clearBanner(container: ViewGroup) {
        val banner = synchronized(currentBanners) { currentBanners.remove(container) }
        banner?.view?.let { bannerView ->
            (bannerView.parent as? ViewGroup)?.removeView(bannerView)
        }
    }

    private fun isBannerCurrent(container: ViewGroup, generation: Int): Boolean =
        synchronized(bannerGenerations) { bannerGenerations[container]?.get() == generation }

    private fun nextBannerGeneration(container: ViewGroup): Int =
        synchronized(bannerGenerations) {
            bannerGenerations.getOrPut(container) { AtomicInteger(0) }.incrementAndGet()
        }

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) action() else mainHandler.post { action() }
    }

    /**
     * Destroys the Unity banner rendered into [container] and drops any request
     * still in flight for it.
     *
     * Pass the host container whenever the caller owns one placement: several
     * hosts can be alive at once, and a host that leaves the screen must not
     * tear down a banner rendered into a different container. Passing null tears
     * down every placement, which is what a single-host screen wants.
     */
    fun destroyBanner(container: ViewGroup? = null) {
        if (container == null) {
            val hosting = synchronized(currentBanners) { currentBanners.keys.toList() }
            hosting.forEach { destroyBanner(it) }
            return
        }
        nextBannerGeneration(container)
        runOnMain { clearBanner(container) }
    }

    // ── Interstitial ──────────────────────────────────────────────────────

    /**
     * Shows a Unity interstitial if one is ready and the cooldown has elapsed.
     * Always calls [onDismissed] when done.
     */
    fun showInterstitial(
        activity: Activity,
        onDismissed: () -> Unit = {},
        onUnavailable: (() -> Unit)? = null,
        ignoreCooldown: Boolean = false
    ) {
        if (!shouldShowAds(activity)) {
            onDismissed()
            return
        }
        if (!isInitialised) {
            Log.i(TAG, "Unity interstitial skipped - SDK not initialized")
            onUnavailable?.invoke() ?: onDismissed()
            preloadAds(activity)
            return
        }
        if (!ignoreCooldown && !FullscreenAdPolicy.canShowInterstitial(activity)) {
            onDismissed()
            return
        }
        val ad = synchronized(this) {
            interstitialAd.also { interstitialAd = null }
        }
        if (ad == null) {
            Log.i(TAG, "Unity interstitial not ready")
            onUnavailable?.invoke() ?: onDismissed()
            requestInterstitial()
            return
        }
        if (!interstitialShowing.compareAndSet(false, true)) {
            synchronized(this) {
                if (interstitialAd == null) interstitialAd = ad
            }
            onUnavailable?.invoke() ?: onDismissed()
            return
        }
        try {
            ad.show(
                activity,
                ShowConfiguration.Builder().build(),
                object : InterstitialShowListener {
                    override fun onStarted(ad: InterstitialAd) {
                        // Unity confirms the fullscreen display at onStarted.
                        FullscreenAdPolicy.recordFullscreenShown(activity)
                        Log.i(TAG, "Unity interstitial started")
                    }

                    override fun onClicked(ad: InterstitialAd) {
                        Log.i(TAG, "Unity interstitial clicked")
                    }

                    override fun onCompleted(ad: InterstitialAd, state: ShowFinishState) {
                        Log.i(TAG, "Unity interstitial complete: $state")
                        interstitialShowing.set(false)
                        requestInterstitial()
                        onDismissed()
                    }

                    override fun onFailed(ad: InterstitialAd, error: UnityAdsError) {
                        Log.w(TAG, "Unity interstitial show failed: $error")
                        interstitialShowing.set(false)
                        requestInterstitial()
                        onUnavailable?.invoke() ?: onDismissed()
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show Unity interstitial", e)
            interstitialShowing.set(false)
            requestInterstitial()
            onUnavailable?.invoke() ?: onDismissed()
        }
    }

    // ── Rewarded ──────────────────────────────────────────────────────────

    /**
     * Shows a Unity rewarded video ad.
     * [onRewarded] fires only when the user fully watches the ad.
     * [onDismissed] always fires when the ad closes.
     */
    fun showRewarded(
        activity: Activity,
        onRewarded: () -> Unit = {},
        onDismissed: () -> Unit = {},
        onUnavailable: (() -> Unit)? = null,
        ignoreCooldown: Boolean = false
    ) {
        if (!shouldShowAds(activity)) {
            onDismissed()
            return
        }
        if (!ignoreCooldown && !FullscreenAdPolicy.canShowFullscreen(activity)) {
            Log.i(TAG, "Unity rewarded skipped - fullscreen cooldown is active")
            onDismissed()
            return
        }
        if (!isInitialised) {
            Log.i(TAG, "Unity rewarded skipped - SDK not initialized")
            onUnavailable?.invoke() ?: onDismissed()
            preloadAds(activity)
            return
        }
        val ad = synchronized(this) {
            rewardedAd.also { rewardedAd = null }
        }
        if (ad == null) {
            Log.i(TAG, "Unity rewarded not ready")
            onUnavailable?.invoke() ?: onDismissed()
            requestRewarded()
            return
        }
        if (!rewardedShowing.compareAndSet(false, true)) {
            synchronized(this) {
                if (rewardedAd == null) rewardedAd = ad
            }
            onUnavailable?.invoke() ?: onDismissed()
            return
        }
        try {
            val rewardDelivered = AtomicBoolean(false)
            ad.show(
                activity,
                ShowConfiguration.Builder().build(),
                object : RewardedShowListener {
                    override fun onStarted(ad: RewardedAd) {
                        FullscreenAdPolicy.recordFullscreenShown(activity)
                        Log.i(TAG, "Unity rewarded ad started")
                    }

                    override fun onClicked(ad: RewardedAd) {
                        Log.i(TAG, "Unity rewarded ad clicked")
                    }

                    override fun onRewarded(ad: RewardedAd) {
                        if (rewardDelivered.compareAndSet(false, true)) {
                            onRewarded()
                        }
                    }

                    override fun onCompleted(ad: RewardedAd, state: ShowFinishState) {
                        Log.i(TAG, "Unity rewarded ad complete: $state")
                        rewardedShowing.set(false)
                        requestRewarded()
                        onDismissed()
                    }

                    override fun onFailed(ad: RewardedAd, error: UnityAdsError) {
                        Log.w(TAG, "Unity rewarded ad show failed: $error")
                        rewardedShowing.set(false)
                        requestRewarded()
                        onUnavailable?.invoke() ?: onDismissed()
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show Unity rewarded", e)
            rewardedShowing.set(false)
            requestRewarded()
            onUnavailable?.invoke() ?: onDismissed()
        }
    }
}
