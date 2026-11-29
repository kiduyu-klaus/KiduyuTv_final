package com.kiduyuk.klausk.kiduyutv.util

import android.util.Log
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/**
 * Loads every ad-network identifier from app_config/ads_configuration.
 *
 * The loader intentionally has no hardcoded production fallback. An ad network
 * remains unavailable until Firebase supplies a valid configuration snapshot.
 * This prevents stale identifiers from being silently used after a remote
 * configuration change.
 */
object AdsConfiguration {
    private const val TAG = "AdsConfiguration"
    private const val CONFIG_PATH = "app_config/ads_configuration"

    @Volatile
    private var activeConfig: Config? = null

    @Volatile
    private var firebaseListener: ValueEventListener? = null

    /** Returns the latest valid configuration, or null while loading/invalid. */
    val current: Config?
        get() = activeConfig

    /**
     * Starts the realtime Firebase listener for the new ads_configuration node.
     * Calling this method more than once is safe.
     */
    fun startFirebaseSync() {
        if (firebaseListener != null) return

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val parsed = parseConfig(snapshot)
                activeConfig = parsed
                Log.i(
                    TAG,
                    "Loaded ads_configuration: " +
                        "admob=${parsed.admob.enabled}, " +
                        "startIo=${parsed.startIo.enabled}, " +
                        "unity=${parsed.unityAds.enabled}, " +
                        "inMobi=${parsed.inMobi.enabled}, " +
                        "wortise=${parsed.wortise.enabled}"
                )
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Failed to load $CONFIG_PATH: ${error.message}")
            }
        }

        firebaseListener = listener
        FirebaseDatabase.getInstance().getReference(CONFIG_PATH).addValueEventListener(listener)
    }

    /** Stops the realtime listener, primarily for tests or controlled teardown. */
    fun stopFirebaseSync() {
        val listener = firebaseListener ?: return
        FirebaseDatabase.getInstance()
            .getReference(CONFIG_PATH)
            .removeEventListener(listener)
        firebaseListener = null
    }

    private fun parseConfig(snapshot: DataSnapshot): Config {
        return Config(
            admob = parseAdMob(snapshot.child("admob")),
            startIo = parseStartIo(snapshot.child("start_io")),
            unityAds = parseUnity(snapshot.child("unity_ads")),
            inMobi = parseInMobi(snapshot.child("inmobi")),
            wortise = parseWortise(snapshot.child("wortise"))
        )
    }

    private fun parseAdMob(snapshot: DataSnapshot): AdMobConfig {
        return AdMobConfig(
            enabled = snapshot.boolean("enabled"),
            phoneAppId = snapshot.string("app_ids/phone"),
            tvAppId = snapshot.string("app_ids/tv"),
            phoneProduction = parseAdMobUnits(snapshot.child("production_ad_units/phone")),
            tvProduction = parseAdMobUnits(snapshot.child("production_ad_units/tv")),
            phoneTest = parseAdMobUnits(snapshot.child("test_ad_units/phone")),
            tvTest = parseAdMobUnits(snapshot.child("test_ad_units/tv")),
            useTestAds = snapshot.boolean("use_test_ads")
        )
    }

    private fun parseAdMobUnits(snapshot: DataSnapshot): AdMobUnits {
        return AdMobUnits(
            adaptiveBanner = snapshot.string("adaptive_banner"),
            appOpen = snapshot.string("app_open"),
            interstitial = snapshot.string("interstitial"),
            nativeUnit = snapshot.string("native"),
            rewarded = snapshot.string("rewarded"),
            rewardedInterstitial = snapshot.string("rewarded_interstitial")
        )
    }

    private fun parseStartIo(snapshot: DataSnapshot): StartIoConfig {
        return StartIoConfig(
            enabled = snapshot.boolean("enabled"),
            appId = snapshot.string("app_id"),
            testAds = snapshot.boolean("test_ads")
        )
    }

    private fun parseUnity(snapshot: DataSnapshot): UnityConfig {
        return UnityConfig(
            enabled = snapshot.boolean("enabled"),
            gameId = snapshot.string("game_id"),
            testMode = snapshot.boolean("test_mode"),
            bannerPlacement = snapshot.string("placements/banner"),
            interstitialPlacement = snapshot.string("placements/interstitial"),
            rewardedPlacement = snapshot.string("placements/rewarded")
        )
    }

    private fun parseInMobi(snapshot: DataSnapshot): InMobiConfig {
        return InMobiConfig(
            enabled = snapshot.boolean("enabled"),
            accountId = snapshot.string("account_id"),
            interstitialPlacement = snapshot.long("placements/interstitial"),
            bannerPlacement = snapshot.long("placements/banner"),
            rewardedPlacement = snapshot.long("placements/rewarded"),
            nativePlacement = snapshot.long("placements/native")
        )
    }

    private fun parseWortise(snapshot: DataSnapshot): WortiseConfig {
        return WortiseConfig(
            enabled = snapshot.boolean("enabled"),
            appId = snapshot.string("app_id"),
            appOpenPlacement = snapshot.string("placements/app_open"),
            bannerPlacement = snapshot.string("placements/banner"),
            interstitialPlacement = snapshot.string("placements/interstitial"),
            nativePlacement = snapshot.string("placements/native"),
            rewardedPlacement = snapshot.string("placements/rewarded")
        )
    }

    private fun DataSnapshot.string(path: String): String =
        child(path).getValue(String::class.java)?.trim().orEmpty()

    private fun DataSnapshot.long(path: String): Long = when (val value = child(path).value) {
        is Number -> value.toLong()
        is String -> value.trim().toLongOrNull() ?: 0L
        else -> 0L
    }

    private fun DataSnapshot.boolean(path: String): Boolean = when (val value = child(path).value) {
        is Boolean -> value
        is String -> value.equals("true", ignoreCase = true)
        is Number -> value.toInt() != 0
        else -> false
    }

    /** Complete runtime configuration for all ad networks. */
    data class Config(
        val admob: AdMobConfig,
        val startIo: StartIoConfig,
        val unityAds: UnityConfig,
        val inMobi: InMobiConfig,
        val wortise: WortiseConfig
    )

    /** AdMob app IDs, production units, and test units. */
    data class AdMobConfig(
        val enabled: Boolean,
        val phoneAppId: String,
        val tvAppId: String,
        val phoneProduction: AdMobUnits,
        val tvProduction: AdMobUnits,
        val phoneTest: AdMobUnits,
        val tvTest: AdMobUnits,
        val useTestAds: Boolean
    )

    /** AdMob format-to-unit mapping. */
    data class AdMobUnits(
        val adaptiveBanner: String,
        val appOpen: String,
        val interstitial: String,
        val nativeUnit: String,
        val rewarded: String,
        val rewardedInterstitial: String
    )

    /** Start.io application configuration. Placements are SDK-managed. */
    data class StartIoConfig(
        val enabled: Boolean,
        val appId: String,
        val testAds: Boolean
    )

    /** Unity Ads game and placement configuration. */
    data class UnityConfig(
        val enabled: Boolean,
        val gameId: String,
        val testMode: Boolean,
        val bannerPlacement: String,
        val interstitialPlacement: String,
        val rewardedPlacement: String
    )

    /** InMobi account and numeric placement configuration. */
    data class InMobiConfig(
        val enabled: Boolean,
        val accountId: String,
        val interstitialPlacement: Long,
        val bannerPlacement: Long,
        val rewardedPlacement: Long,
        val nativePlacement: Long
    )

    /** Wortise application and format placement configuration. */
    data class WortiseConfig(
        val enabled: Boolean,
        val appId: String,
        val appOpenPlacement: String,
        val bannerPlacement: String,
        val interstitialPlacement: String,
        val nativePlacement: String,
        val rewardedPlacement: String
    )
}
