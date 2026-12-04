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
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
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
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsError
import com.unity3d.ads.UnityAdsExperimental
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object UnityAdsManager {
    private const val TAG = "UnityAdsManager"
    private const val INTERSTITIAL_RETRY_DELAY_MS = 30_000L

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _adsReady = MutableStateFlow(false)
    val adsReady: StateFlow<Boolean> = _adsReady.asStateFlow()
    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private var consentFlowStarted = false
    private var sdkReady = false
    private var interstitialLoadInProgress = false
    private var interstitialAd: InterstitialAd? = null

    @OptIn(UnityAdsExperimental::class)
    fun requestConsentAndInitialize(activity: Activity) {
        if (consentFlowStarted) return
        consentFlowStarted = true

        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        val requestParameters = ConsentRequestParameters.Builder().build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            requestParameters,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.e(TAG, "Consent form failed: ${formError.message}")
                    }
                    updatePrivacyOptionsState(consentInformation)
                    initializeIfAllowed(activity, consentInformation)
                }
            },
            { requestError ->
                Log.e(TAG, "Consent information update failed: ${requestError.message}")
                updatePrivacyOptionsState(consentInformation)
                initializeIfAllowed(activity, consentInformation)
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
                Log.e(TAG, "Privacy options form failed: ${formError.message}")
            }
            updatePrivacyOptionsState(consentInformation)
        }
    }

    @OptIn(UnityAdsExperimental::class)
    fun loadBanner(onLoaded: (BannerAd?) -> Unit) {
        if (!BuildConfig.UNITY_BANNER_ENABLED || !sdkReady) {
            onLoaded(null)
            return
        }

        val listener = object : BannerShowListener {
            override fun onImpression(ad: BannerAd) = Unit

            override fun onClicked(ad: BannerAd) {
                Log.d(TAG, "Banner clicked")
            }

            override fun onFailedToShow(ad: BannerAd, error: UnityAdsError) {
                Log.e(TAG, "Banner failed to show: ${error.message}")
            }
        }
        val configuration = BannerConfiguration.Builder(
            BuildConfig.UNITY_BANNER_PLACEMENT_ID,
            BannerSize(320, 50),
            listener
        ).build()

        BannerAd.load(configuration) { banner, error ->
            if (banner == null) {
                Log.w(TAG, "Banner load failed: ${error?.message}")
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

    @OptIn(UnityAdsExperimental::class)
    private fun showInterstitialWhenResumed(
        activity: ComponentActivity,
        continuePlayback: () -> Unit
    ) {
        val ad = interstitialAd
        if (!sdkReady || ad == null || activity.isFinishing || activity.isDestroyed) {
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
                    Log.e(TAG, "Interstitial show failed: ${error.message}")
                    continueOnce()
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
            Log.i(TAG, "Ads disabled until consent allows ad requests")
            return
        }
        if (sdkReady || activity.isFinishing || activity.isDestroyed) return

        val configuration = InitializationConfiguration.Builder(BuildConfig.UNITY_ANDROID_GAME_ID)
            .withContext(activity.applicationContext)
            .withTestMode(BuildConfig.DEBUG)
            .build()

        UnityAds.initialize(
            configuration,
            InitializationListener { error ->
                if (error != null) {
                    Log.e(TAG, "Unity Ads initialization failed: ${error.message}")
                    return@InitializationListener
                }

                sdkReady = true
                _adsReady.value = true
                Log.i(TAG, "Unity Ads initialized; consent status=${consentInformation.consentStatus}")
                loadInterstitial()
            }
        )
    }

    @OptIn(UnityAdsExperimental::class)
    private fun loadInterstitial() {
        if (!sdkReady || interstitialLoadInProgress || interstitialAd != null) return
        interstitialLoadInProgress = true

        val configuration =
            LoadConfiguration.Builder(BuildConfig.UNITY_INTERSTITIAL_PLACEMENT_ID).build()
        InterstitialAd.load(configuration) { loadedAd, error ->
            interstitialLoadInProgress = false
            if (loadedAd == null) {
                Log.w(TAG, "Interstitial load failed: ${error?.message}")
                mainHandler.postDelayed(
                    { loadInterstitial() },
                    INTERSTITIAL_RETRY_DELAY_MS
                )
                return@load
            }

            interstitialAd = loadedAd
            loadedAd.onAdExpired = AdExpiredListener { expiredAd ->
                if (interstitialAd === expiredAd) {
                    interstitialAd = null
                    loadInterstitial()
                }
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
