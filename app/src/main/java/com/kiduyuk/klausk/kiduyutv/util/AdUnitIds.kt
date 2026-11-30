package com.kiduyuk.klausk.kiduyutv.util

import com.kiduyuk.klausk.kiduyutv.BuildConfig

/**
 * Local Google ad-unit IDs.
 *
 * Ad-unit selection is intentionally build-local so ad startup never waits on
 * Firebase configuration or changes IDs after the process has started.
 */
object AdUnitIds {
    private const val DEFAULT_PHONE_ADAPTIVE_BANNER = "ca-app-pub-3803477439180910/9170990617"
    private const val DEFAULT_PHONE_INTERSTITIAL_UNIT = "ca-app-pub-3803477439180910/5295324788"
    private const val DEFAULT_PHONE_REWARDED_UNIT = "ca-app-pub-3803477439180910/3982243116"
    private const val DEFAULT_PHONE_REWARDED_INTERSTITIAL_UNIT = "ca-app-pub-3803477439180910/1751398697"
    private const val DEFAULT_PHONE_APP_OPEN_UNIT = "ca-app-pub-3803477439180910/9694976435"
    private const val DEFAULT_PHONE_NATIVE_UNIT = "ca-app-pub-3803477439180910/5035465131"

    private const val DEFAULT_TV_ADAPTIVE_BANNER = "ca-app-pub-3803477439180910/9170990617"
    private const val DEFAULT_TV_INTERSTITIAL_UNIT = "ca-app-pub-3803477439180910/5295324788"
    private const val DEFAULT_TV_REWARDED_UNIT = "ca-app-pub-3803477439180910/3982243116"
    private const val DEFAULT_TV_REWARDED_INTERSTITIAL_UNIT = "ca-app-pub-3803477439180910/1751398697"
    private const val DEFAULT_TV_APP_OPEN_UNIT = "ca-app-pub-3803477439180910/9694976435"
    private const val DEFAULT_TV_NATIVE_UNIT = "ca-app-pub-3803477439180910/5035465131"

    private const val DEFAULT_TEST_ADAPTIVE_BANNER = "ca-app-pub-3940256099942544/9214589741"
    private const val DEFAULT_TEST_INTERSTITIAL_UNIT = "ca-app-pub-3940256099942544/1033173712"
    private const val DEFAULT_TEST_REWARDED_UNIT = "ca-app-pub-3940256099942544/5224354917"
    private const val DEFAULT_TEST_REWARDED_INTERSTITIAL_UNIT = "ca-app-pub-3940256099942544/5354046379"
    private const val DEFAULT_TEST_APP_OPEN_UNIT = "ca-app-pub-3940256099942544/9257395921"
    private const val DEFAULT_TEST_NATIVE_UNIT = "ca-app-pub-3940256099942544/2247696110"

    private val phoneProduction = DeviceAdUnitIds(
        DEFAULT_PHONE_ADAPTIVE_BANNER,
        DEFAULT_PHONE_INTERSTITIAL_UNIT,
        DEFAULT_PHONE_REWARDED_UNIT,
        DEFAULT_PHONE_REWARDED_INTERSTITIAL_UNIT,
        DEFAULT_PHONE_APP_OPEN_UNIT,
        DEFAULT_PHONE_NATIVE_UNIT
    )
    private val tvProduction = DeviceAdUnitIds(
        DEFAULT_TV_ADAPTIVE_BANNER,
        DEFAULT_TV_INTERSTITIAL_UNIT,
        DEFAULT_TV_REWARDED_UNIT,
        DEFAULT_TV_REWARDED_INTERSTITIAL_UNIT,
        DEFAULT_TV_APP_OPEN_UNIT,
        DEFAULT_TV_NATIVE_UNIT
    )
    private val testIds = DeviceAdUnitIds(
        DEFAULT_TEST_ADAPTIVE_BANNER,
        DEFAULT_TEST_INTERSTITIAL_UNIT,
        DEFAULT_TEST_REWARDED_UNIT,
        DEFAULT_TEST_REWARDED_INTERSTITIAL_UNIT,
        DEFAULT_TEST_APP_OPEN_UNIT,
        DEFAULT_TEST_NATIVE_UNIT
    )

    private val phoneIds = if (BuildConfig.DEBUG) testIds else phoneProduction
    private val tvIds = if (BuildConfig.DEBUG) testIds else tvProduction

    val PHONE_BANNER: String get() = phoneIds.banner
    val PHONE_INTERSTITIAL: String get() = phoneIds.interstitial
    val PHONE_REWARDED: String get() = phoneIds.rewarded
    val PHONE_REWARDED_INTERSTITIAL: String get() = phoneIds.rewardedInterstitial
    val PHONE_APP_OPEN: String get() = phoneIds.appOpen
    val PHONE_NATIVE: String get() = phoneIds.native

    val TV_BANNER: String get() = tvIds.banner
    val TV_INTERSTITIAL: String get() = tvIds.interstitial
    val TV_REWARDED: String get() = tvIds.rewarded
    val TV_REWARDED_INTERSTITIAL: String get() = tvIds.rewardedInterstitial
    val TV_APP_OPEN: String get() = tvIds.appOpen
    val TV_NATIVE: String get() = tvIds.native

    private data class DeviceAdUnitIds(
        val banner: String,
        val interstitial: String,
        val rewarded: String,
        val rewardedInterstitial: String,
        val appOpen: String,
        val native: String
    )
}
