package com.kiduyuk.klausk.kiduyutv.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.whenResumed
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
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
import com.unity3d.ads.RewardedAd
import com.unity3d.ads.RewardedShowListener
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsError
import com.unity3d.ads.UnityAdsExperimental
import java.lang.ref.WeakReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object UnityAdsManager {
    private const val TAG = "UnityAdsManager"
    private const val RETRY_DELAY_MS = 30_000L
    private const val MAX_LOAD_RETRIES = 3

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _adsReady = MutableStateFlow(false)
    val adsReady: StateFlow<Boolean> = _adsReady.asStateFlow()
    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    // These methods are called from Activity/SDK callbacks, which are main-thread callbacks.
    // Keeping the state here prevents duplicate requests across recreated Compose screens.
    private var consentFlowInProgress = false
    private var consentRetryScheduled = false
    private var initializationInProgress = false
    private var initializationRetryScheduled = false
    private var sdkReady = false
    private var adRequestsAllowed = false

    private var interstitialLoadInProgress = false
    private var interstitialRetryScheduled = false
    private var interstitialLoadRetries = 0
    private var interstitialAd: InterstitialAd? = null

    private var rewardedLoadInProgress = false
    private var rewardedRetryScheduled = false
    private var rewardedLoadRetries = 0
    private var rewardedAd: RewardedAd? = null

    @OptIn(UnityAdsExperimental::class)
    fun requestConsentAndInitialize(activity: Activity) {
        if (sdkReady && adRequestsAllowed) return
        if (consentFlowInProgress) return

        consentFlowInProgress = true
        val activityRef = WeakReference(activity)
        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        val requestParameters = ConsentRequestParameters.Builder().build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            requestParameters,
            {
                val currentActivity = activityRef.get()
                if (currentActivity == null || currentActivity.isFinishing || currentActivity.isDestroyed) {
                    consentFlowInProgress = false
                } else {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(currentActivity) { formError ->
                        if (formError != null) {
                            Log.e(TAG, "Consent form failed: ${formatUmpError(formError)}")
                        }
                        updatePrivacyOptionsState(consentInformation)
                        consentFlowInProgress = false
                        initializeIfAllowed(currentActivity, consentInformation)
                    }
                }
            },
            { requestError ->
                Log.e(TAG, "Consent information update failed: ${formatUmpError(requestError)}")
                updatePrivacyOptionsState(consentInformation)
                consentFlowInProgress = false
                if (consentInformation.canRequestAds()) {
                    initializeIfAllowed(activity, consentInformation)
                } else {
                    scheduleConsentRetry(activity)
                }
            }
        )
    }

    @OptIn(UnityAdsExperimental::class)
    fun showPrivacyOptions(context: Context) {
        val activity = context.findActivity()
        if (activity == null) {
            Log.e(TAG, "Cannot show privacy options without an Activity")
            return
        }

        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            if (formError != null) {
                Log.e(TAG, "Privacy options form failed: ${formatUmpError(formError)}")
            }
            updatePrivacyOptionsState(consentInformation)
            adRequestsAllowed = consentInformation.canRequestAds()
            if (!adRequestsAllowed) {
                clearCachedAds()
            } else if (!sdkReady) {
                initializeIfAllowed(activity, consentInformation)
            } else {
                _adsReady.value = true
                loadInterstitial()
            }
        }
    }

    /**
     * Pass an explicit, authoritative personalized-ad decision from the app's CMP.
     * Do not infer this value from UMP ConsentStatus or canRequestAds().
     */
    @OptIn(UnityAdsExperimental::class)
    fun setPersonalizedAdsConsent(granted: Boolean) {
        UnityAds.userConsent = granted
        Log.i(TAG, "Unity personalized-ad consent signal updated: granted=$granted")
    }

    @OptIn(UnityAdsExperimental::class)
    fun loadBanner(onLoaded: (BannerAd?) -> Unit) {
        if (!BuildConfig.UNITY_BANNER_ENABLED || !sdkReady || !adRequestsAllowed) {
            onLoaded(null)
            return
        }

        val listener = object : BannerShowListener {
            override fun onImpression(ad: BannerAd) = Unit

            override fun onClicked(ad: BannerAd) {
                Log.d(TAG, "Banner clicked")
            }

            override fun onFailedToShow(ad: BannerAd, error: UnityAdsError) {
                Log.e(TAG, "Banner failed to show: ${formatError(error)}")
            }
        }
        val configuration = BannerConfiguration.Builder(
            BuildConfig.UNITY_BANNER_PLACEMENT_ID,
            BannerSize(320, 50),
            listener
        ).build()

        BannerAd.load(configuration) { banner, error ->
            if (banner == null) {
                Log.w(TAG, "Banner load failed: ${formatError(error)}")
            }
            onLoaded(banner)
        }
    }

    @OptIn(UnityAdsExperimental::class)
    fun showInterstitialBeforePlayback(
        activity: ComponentActivity,
        continuePlayback: () -> Unit
    ) {
        activity.lifecycleScope.launch {
            activity.lifecycle.whenResumed {
                showInterstitialWhenResumed(activity, continuePlayback)
            }
        }
    }

    /**
     * Shows a preloaded rewarded ad when available. The caller owns the reward, and
     * must grant it only from onRewarded. Playback or UI continuation always runs
     * once after completion or failure.
     */
    @OptIn(UnityAdsExperimental::class)
    fun showRewarded(
        activity: ComponentActivity,
        onRewarded: () -> Unit,
        onFinished: () -> Unit = {}
    ) {
        activity.lifecycleScope.launch {
            activity.lifecycle.whenResumed {
                showRewardedWhenResumed(activity, onRewarded, onFinished)
            }
        }
    }

    @OptIn(UnityAdsExperimental::class)
    fun preloadRewarded() {
        loadRewarded()
    }

    @OptIn(UnityAdsExperimental::class)
    private fun showInterstitialWhenResumed(
        activity: ComponentActivity,
        continuePlayback: () -> Unit
    ) {
        val ad = interstitialAd
        if (!sdkReady || !adRequestsAllowed || ad == null || activity.isFinishing || activity.isDestroyed) {
            if (sdkReady && adRequestsAllowed) loadInterstitial()
            continuePlayback()
            return
        }

        interstitialAd = null
        var continued = false
        fun continueOnce() {
            if (continued) return
            continued = true
            if (!activity.isFinishing && !activity.isDestroyed) {
                continuePlayback()
            }
            loadInterstitial()
        }

        ad.show(
            activity,
            ShowConfiguration.Builder().build(),
            object : InterstitialShowListener {
                override fun onStarted(unityAd: InterstitialAd) = Unit

                override fun onClicked(unityAd: InterstitialAd) {
                    Log.d(TAG, "Interstitial clicked")
                }

                override fun onCompleted(unityAd: InterstitialAd, state: ShowFinishState) {
                    continueOnce()
                }

                override fun onFailed(unityAd: InterstitialAd, error: UnityAdsError) {
                    Log.e(TAG, "Interstitial show failed: ${formatError(error)}")
                    continueOnce()
                }
            }
        )
    }

    @OptIn(UnityAdsExperimental::class)
    private fun showRewardedWhenResumed(
        activity: ComponentActivity,
        onRewarded: () -> Unit,
        onFinished: () -> Unit
    ) {
        val ad = rewardedAd
        if (!sdkReady || !adRequestsAllowed || ad == null || activity.isFinishing || activity.isDestroyed) {
            if (sdkReady && adRequestsAllowed) loadRewarded()
            onFinished()
            return
        }

        rewardedAd = null
        var rewarded = false
        var finished = false
        fun finishOnce() {
            if (finished) return
            finished = true
            if (!activity.isFinishing && !activity.isDestroyed) onFinished()
            loadRewarded()
        }

        ad.show(
            activity,
            ShowConfiguration.Builder().build(),
            object : RewardedShowListener {
                override fun onStarted(unityAd: RewardedAd) = Unit

                override fun onClicked(unityAd: RewardedAd) {
                    Log.d(TAG, "Rewarded ad clicked")
                }

                override fun onRewarded(unityAd: RewardedAd) {
                    if (!rewarded) {
                        rewarded = true
                        onRewarded()
                    }
                }

                override fun onCompleted(unityAd: RewardedAd, state: ShowFinishState) {
                    finishOnce()
                }

                override fun onFailed(unityAd: RewardedAd, error: UnityAdsError) {
                    Log.e(TAG, "Rewarded show failed: ${formatError(error)}")
                    finishOnce()
                }
            }
        )
    }

    private fun updatePrivacyOptionsState(consentInformation: ConsentInformation) {
        _privacyOptionsRequired.value =
            consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    @OptIn(UnityAdsExperimental::class)
    private fun initializeIfAllowed(
        activity: Activity,
        consentInformation: ConsentInformation
    ) {
        if (!consentInformation.canRequestAds()) {
            adRequestsAllowed = false
            _adsReady.value = false
            Log.i(TAG, "Ads disabled until consent allows ad requests")
            return
        }
        if (sdkReady || initializationInProgress || activity.isFinishing || activity.isDestroyed) return

        adRequestsAllowed = true
        initializationInProgress = true
        val activityRef = WeakReference(activity)
        val configuration = InitializationConfiguration.Builder(BuildConfig.UNITY_ANDROID_GAME_ID)
            .withContext(activity.applicationContext)
            .withTestMode(BuildConfig.DEBUG)
            .build()

        UnityAds.initialize(
            configuration,
            InitializationListener { error ->
                initializationInProgress = false
                if (error != null) {
                    sdkReady = false
                    adRequestsAllowed = false
                    _adsReady.value = false
                    Log.e(TAG, "Unity Ads initialization failed: ${formatError(error)}")
                    activityRef.get()?.let { scheduleInitializationRetry(it) }
                    return@InitializationListener
                }

                sdkReady = true
                adRequestsAllowed = true
                _adsReady.value = true
                Log.i(TAG, "Unity Ads initialized; consent status=${consentInformation.consentStatus}")
                loadInterstitial()
            }
        )
    }

    @OptIn(UnityAdsExperimental::class)
    private fun loadInterstitial() {
        if (!sdkReady || !adRequestsAllowed || interstitialLoadInProgress || interstitialAd != null) return
        interstitialLoadInProgress = true

        val configuration =
            LoadConfiguration.Builder(BuildConfig.UNITY_INTERSTITIAL_PLACEMENT_ID).build()
        InterstitialAd.load(configuration) { loadedAd, error ->
            interstitialLoadInProgress = false
            if (loadedAd == null) {
                Log.w(TAG, "Interstitial load failed: ${formatError(error)}")
                scheduleInterstitialRetry()
                return@load
            }
            if (!sdkReady || !adRequestsAllowed) return@load

            interstitialLoadRetries = 0
            interstitialAd = loadedAd
            loadedAd.onAdExpired = AdExpiredListener { expiredAd ->
                if (interstitialAd === expiredAd) {
                    interstitialAd = null
                    loadInterstitial()
                }
            }
        }
    }

    @OptIn(UnityAdsExperimental::class)
    private fun loadRewarded() {
        if (!sdkReady || !adRequestsAllowed || rewardedLoadInProgress || rewardedAd != null) return
        rewardedLoadInProgress = true

        val configuration =
            LoadConfiguration.Builder(BuildConfig.UNITY_REWARDED_PLACEMENT_ID).build()
        RewardedAd.load(configuration) { loadedAd, error ->
            rewardedLoadInProgress = false
            if (loadedAd == null) {
                Log.w(TAG, "Rewarded load failed: ${formatError(error)}")
                scheduleRewardedRetry()
                return@load
            }
            if (!sdkReady || !adRequestsAllowed) return@load

            rewardedLoadRetries = 0
            rewardedAd = loadedAd
            loadedAd.onAdExpired = AdExpiredListener { expiredAd ->
                if (rewardedAd === expiredAd) {
                    rewardedAd = null
                    loadRewarded()
                }
            }
        }
    }

    private fun scheduleConsentRetry(activity: Activity) {
        if (consentRetryScheduled || activity.isFinishing || activity.isDestroyed) return
        consentRetryScheduled = true
        val activityRef = WeakReference(activity)
        mainHandler.postDelayed({
            consentRetryScheduled = false
            activityRef.get()?.let { requestConsentAndInitialize(it) }
        }, RETRY_DELAY_MS)
    }

    private fun scheduleInitializationRetry(activity: Activity) {
        if (initializationRetryScheduled || activity.isFinishing || activity.isDestroyed) return
        initializationRetryScheduled = true
        val activityRef = WeakReference(activity)
        mainHandler.postDelayed({
            initializationRetryScheduled = false
            activityRef.get()?.let { requestConsentAndInitialize(it) }
        }, RETRY_DELAY_MS)
    }

    private fun scheduleInterstitialRetry() {
        if (interstitialRetryScheduled || interstitialLoadRetries >= MAX_LOAD_RETRIES) return
        interstitialRetryScheduled = true
        interstitialLoadRetries += 1
        mainHandler.postDelayed({
            interstitialRetryScheduled = false
            loadInterstitial()
        }, RETRY_DELAY_MS * interstitialLoadRetries)
    }

    private fun scheduleRewardedRetry() {
        if (rewardedRetryScheduled || rewardedLoadRetries >= MAX_LOAD_RETRIES) return
        rewardedRetryScheduled = true
        rewardedLoadRetries += 1
        mainHandler.postDelayed({
            rewardedRetryScheduled = false
            loadRewarded()
        }, RETRY_DELAY_MS * rewardedLoadRetries)
    }

    private fun clearCachedAds() {
        interstitialAd = null
        rewardedAd = null
        interstitialLoadInProgress = false
        rewardedLoadInProgress = false
        _adsReady.value = false
    }

    private fun formatError(error: UnityAdsError?): String =
        error?.let { "code=${it.code}, message=${it.message}" } ?: "unknown error"

    private fun formatUmpError(error: FormError?): String =
        error?.let { "code=${it.errorCode}, message=${it.message}" } ?: "unknown error"

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
