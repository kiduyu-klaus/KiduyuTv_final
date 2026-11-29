package com.kiduyuk.klausk.kiduyutv.util

import android.util.Log
import com.kiduyuk.klausk.kiduyutv.BuildConfig

/**
 * Provides AdMob identifiers from the shared [AdsConfiguration] snapshot.
 *
 * The public property names remain stable so existing ad views and managers do
 * not need to know how Firebase stores the configuration.
 */
object AdUnitIds {
    private const val TAG = "AdUnitIds"

    /** Starts the shared ads_configuration listener. */
    fun startFirebaseSync() {
        AdsConfiguration.startFirebaseSync()
    }

    /** Stops the shared ads_configuration listener. */
    fun stopFirebaseSync() {
        AdsConfiguration.stopFirebaseSync()
    }

    /** Phone adaptive banner unit, or an empty string while configuration is unavailable. */
    val PHONE_BANNER: String get() = phoneUnits()?.adaptiveBanner.orEmpty()
    /** Phone interstitial unit, or an empty string while configuration is unavailable. */
    val PHONE_INTERSTITIAL: String get() = phoneUnits()?.interstitial.orEmpty()
    /** Phone rewarded unit, or an empty string while configuration is unavailable. */
    val PHONE_REWARDED: String get() = phoneUnits()?.rewarded.orEmpty()
    /** Phone rewarded-interstitial unit, or an empty string while configuration is unavailable. */
    val PHONE_REWARDED_INTERSTITIAL: String get() = phoneUnits()?.rewardedInterstitial.orEmpty()
    /** Phone app-open unit, or an empty string while configuration is unavailable. */
    val PHONE_APP_OPEN: String get() = phoneUnits()?.appOpen.orEmpty()
    /** Phone native unit, or an empty string while configuration is unavailable. */
    val PHONE_NATIVE: String get() = phoneUnits()?.nativeUnit.orEmpty()

    /** TV adaptive banner unit, or an empty string while configuration is unavailable. */
    val TV_BANNER: String get() = tvUnits()?.adaptiveBanner.orEmpty()
    /** TV interstitial unit, or an empty string while configuration is unavailable. */
    val TV_INTERSTITIAL: String get() = tvUnits()?.interstitial.orEmpty()
    /** TV rewarded unit, or an empty string while configuration is unavailable. */
    val TV_REWARDED: String get() = tvUnits()?.rewarded.orEmpty()
    /** TV rewarded-interstitial unit, or an empty string while configuration is unavailable. */
    val TV_REWARDED_INTERSTITIAL: String get() = tvUnits()?.rewardedInterstitial.orEmpty()
    /** TV app-open unit, or an empty string while configuration is unavailable. */
    val TV_APP_OPEN: String get() = tvUnits()?.appOpen.orEmpty()
    /** TV native unit, or an empty string while configuration is unavailable. */
    val TV_NATIVE: String get() = tvUnits()?.nativeUnit.orEmpty()

    /** Returns the configured AdMob app ID for the current device form factor. */
    fun appId(isTv: Boolean): String {
        val config = AdsConfiguration.current?.admob ?: return ""
        return if (isTv) config.tvAppId else config.phoneAppId
    }

    /** Returns whether AdMob is enabled in the Firebase configuration. */
    fun isEnabled(): Boolean = AdsConfiguration.current?.admob?.enabled == true

    /** Returns whether the current build should use Firebase-provided test units. */
    fun useTestAds(): Boolean = BuildConfig.DEBUG && AdsConfiguration.current?.admob?.useTestAds == true

    private fun phoneUnits(): AdsConfiguration.AdMobUnits? {
        val config = AdsConfiguration.current?.admob ?: return null
        return if (useTestAds()) config.phoneTest else config.phoneProduction
    }

    private fun tvUnits(): AdsConfiguration.AdMobUnits? {
        val config = AdsConfiguration.current?.admob ?: return null
        return if (useTestAds()) config.tvTest else config.tvProduction
    }

    /** Logs a useful diagnostic when an ad unit is requested before Firebase has loaded. */
    fun logUnavailableIfNeeded() {
        if (AdsConfiguration.current == null) {
            Log.w(TAG, "ads_configuration has not loaded; suppressing AdMob request")
        }
    }
}
