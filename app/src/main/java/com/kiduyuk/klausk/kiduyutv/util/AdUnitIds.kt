package com.kiduyuk.klausk.kiduyutv.util

import android.util.Log
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.kiduyuk.klausk.kiduyutv.BuildConfig

object AdUnitIds {

    private const val TAG = "AdUnitIds"
    private const val CONFIG_PATH = "app_config/ads_configuration"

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

    private val defaultPhoneProduction = DeviceAdUnitIds(
        DEFAULT_PHONE_ADAPTIVE_BANNER, DEFAULT_PHONE_INTERSTITIAL_UNIT,
        DEFAULT_PHONE_REWARDED_UNIT, DEFAULT_PHONE_REWARDED_INTERSTITIAL_UNIT,
        DEFAULT_PHONE_APP_OPEN_UNIT, DEFAULT_PHONE_NATIVE_UNIT
    )
    private val defaultTvProduction = DeviceAdUnitIds(
        DEFAULT_TV_ADAPTIVE_BANNER, DEFAULT_TV_INTERSTITIAL_UNIT,
        DEFAULT_TV_REWARDED_UNIT, DEFAULT_TV_REWARDED_INTERSTITIAL_UNIT,
        DEFAULT_TV_APP_OPEN_UNIT, DEFAULT_TV_NATIVE_UNIT
    )
    private val defaultTest = DeviceAdUnitIds(
        DEFAULT_TEST_ADAPTIVE_BANNER, DEFAULT_TEST_INTERSTITIAL_UNIT,
        DEFAULT_TEST_REWARDED_UNIT, DEFAULT_TEST_REWARDED_INTERSTITIAL_UNIT,
        DEFAULT_TEST_APP_OPEN_UNIT, DEFAULT_TEST_NATIVE_UNIT
    )

    private val defaultConfig = GoogleAdsConfig(
        useTestAds = BuildConfig.DEBUG,
        phoneProduction = defaultPhoneProduction,
        phoneTest = defaultTest,
        tvProduction = defaultTvProduction,
        tvTest = defaultTest
    )

    @Volatile private var activeConfig = defaultConfig
    @Volatile private var firebaseListener: ValueEventListener? = null

    val PHONE_BANNER: String get() = activeConfig.phoneIds.banner
    val PHONE_INTERSTITIAL: String get() = activeConfig.phoneIds.interstitial
    val PHONE_REWARDED: String get() = activeConfig.phoneIds.rewarded
    val PHONE_REWARDED_INTERSTITIAL: String get() = activeConfig.phoneIds.rewardedInterstitial
    val PHONE_APP_OPEN: String get() = activeConfig.phoneIds.appOpen
    val PHONE_NATIVE: String get() = activeConfig.phoneIds.native

    val TV_BANNER: String get() = activeConfig.tvIds.banner
    val TV_INTERSTITIAL: String get() = activeConfig.tvIds.interstitial
    val TV_REWARDED: String get() = activeConfig.tvIds.rewarded
    val TV_REWARDED_INTERSTITIAL: String get() = activeConfig.tvIds.rewardedInterstitial
    val TV_APP_OPEN: String get() = activeConfig.tvIds.appOpen
    val TV_NATIVE: String get() = activeConfig.tvIds.native

    /** Starts a realtime listener for the public app_config/ads_configuration node. */
    fun startFirebaseSync() {
        if (firebaseListener != null) return
        val ref = FirebaseDatabase.getInstance().getReference(CONFIG_PATH)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                activeConfig = parseConfig(snapshot.child("admob"))
                Log.i(TAG, "Loaded Google Ads config from Firebase. useTestAds=${activeConfig.useTestAds}")
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Failed to load Google Ads config from Firebase: ${error.message}")
            }
        }
        firebaseListener = listener
        ref.addValueEventListener(listener)
    }

    fun stopFirebaseSync() {
        val listener = firebaseListener ?: return
        FirebaseDatabase.getInstance().getReference(CONFIG_PATH).removeEventListener(listener)
        firebaseListener = null
    }

    private fun parseConfig(snapshot: DataSnapshot): GoogleAdsConfig {
        val remoteRequestedTestAds = snapshot.boolean("enable_test_ads") || snapshot.boolean("use_test_ads")
        val useTestAds = BuildConfig.DEBUG
        if (remoteRequestedTestAds && !BuildConfig.DEBUG) {
            Log.w(TAG, "Ignoring remote test-ad flag in a release build")
        }

        return GoogleAdsConfig(
            useTestAds = useTestAds,
            phoneProduction = deviceIds(snapshot, defaultPhoneProduction, "production_ad_units/phone", "PHONE"),
            phoneTest = deviceIds(snapshot, defaultTest, "test_ad_units/phone", "TEST_PHONE"),
            // The supplied production IDs are shared by the phone and TV builds.
            // Read the phone production node so an older TV node cannot override them.
            tvProduction = deviceIds(snapshot, defaultPhoneProduction, "production_ad_units/phone", "PHONE"),
            tvTest = deviceIds(snapshot, defaultTest, "test_ad_units/tv", "TEST_TV")
        )
    }

    private fun deviceIds(
        snapshot: DataSnapshot,
        defaults: DeviceAdUnitIds,
        nestedPrefix: String,
        legacyPrefix: String
    ) = DeviceAdUnitIds(
        banner = snapshot.adUnitOrDefault(defaults.banner, "$nestedPrefix/adaptive_banner", "${legacyPrefix}_ADAPTIVE_BANNER", "${legacyPrefix}_BANNER"),
        interstitial = snapshot.adUnitOrDefault(defaults.interstitial, "$nestedPrefix/interstitial", "${legacyPrefix}_INTERSTITIAL_UNIT", "${legacyPrefix}_INTERSTITIAL"),
        rewarded = snapshot.adUnitOrDefault(defaults.rewarded, "$nestedPrefix/rewarded", "${legacyPrefix}_REWARDED_UNIT", "${legacyPrefix}_REWARDED"),
        rewardedInterstitial = snapshot.adUnitOrDefault(defaults.rewardedInterstitial, "$nestedPrefix/rewarded_interstitial", "${legacyPrefix}_REWARDED_INTERSTITIAL_UNIT", "${legacyPrefix}_REWARDED_INTERSTITIAL"),
        appOpen = snapshot.adUnitOrDefault(defaults.appOpen, "$nestedPrefix/app_open", "${legacyPrefix}_APP_OPEN_UNIT", "${legacyPrefix}_APP_OPEN"),
        native = snapshot.adUnitOrDefault(defaults.native, "$nestedPrefix/native", "${legacyPrefix}_NATIVE_UNIT", "${legacyPrefix}_NATIVE")
    )

    private fun DataSnapshot.boolean(key: String): Boolean = when (val value = child(key).value) {
        is Boolean -> value
        is String -> value.equals("true", ignoreCase = true)
        is Number -> value.toInt() != 0
        else -> false
    }

    private fun DataSnapshot.adUnitOrDefault(defaultValue: String, vararg keys: String): String {
        val remoteValue = keys.asSequence()
            .mapNotNull { key -> key.split('/').fold(this) { node, segment -> node.child(segment) }
                .getValue(String::class.java)?.trim() }
            .firstOrNull { it.isValidAdUnitId() }
        return remoteValue ?: defaultValue
    }

    private fun String.isValidAdUnitId(): Boolean =
        matches(Regex("^ca-app-pub-\\d{16}/\\d{10}$"))

    private val GoogleAdsConfig.phoneIds: DeviceAdUnitIds
        get() = if (useTestAds) phoneTest else phoneProduction

    private val GoogleAdsConfig.tvIds: DeviceAdUnitIds
        get() = if (useTestAds) tvTest else tvProduction

    private data class GoogleAdsConfig(
        val useTestAds: Boolean,
        val phoneProduction: DeviceAdUnitIds,
        val phoneTest: DeviceAdUnitIds,
        val tvProduction: DeviceAdUnitIds,
        val tvTest: DeviceAdUnitIds
    )

    private data class DeviceAdUnitIds(
        val banner: String,
        val interstitial: String,
        val rewarded: String,
        val rewardedInterstitial: String,
        val appOpen: String,
        val native: String
    )
}
