package com.kiduyuk.klausk.kiduyutv.application

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.multidex.MultiDexApplication
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.decode.SvgDecoder
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.database.FirebaseDatabase
import com.kiduyuk.klausk.kiduyutv.data.local.database.DatabaseManager
import com.kiduyuk.klausk.kiduyutv.data.model.StreamProviderManager
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.network.AndroidApp
import com.kiduyuk.klausk.kiduyutv.network.NetworkConnectivityChecker
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.ProvidersApi
import com.kiduyuk.klausk.kiduyutv.util.AppOpenAdObserver
import com.kiduyuk.klausk.kiduyutv.util.AuthManager
import com.kiduyuk.klausk.kiduyutv.util.FirebaseManager
import com.kiduyuk.klausk.kiduyutv.util.OnlinePresenceManager
import com.kiduyuk.klausk.kiduyutv.util.LogcatManager
import com.kiduyuk.klausk.kiduyutv.util.NotificationHelper
import com.kiduyuk.klausk.kiduyutv.util.RecommendationScheduler
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
/**
 * A Custom Application class for KiduyuTv.
 * This class handles app-wide initializations and provides a centralized
 * configuration for the Coil image loader.
 */
class KiduyuTvApp : MultiDexApplication(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Initialize Room database manager
        DatabaseManager.init(this)

        // Initialize MyListManager (now uses Room internally)
        MyListManager.init(this)

        // Initialize Ad Blocker (previously in PlayerActivity)
        //AdvancedAdBlocker.init(this)

        // Initialize notification channels
        NotificationHelper.createNotificationChannel(this)
        // Refresh Android TV / Google TV / Fire TV home recommendations in the
        // background. The scheduler is a no-op on ordinary phone devices.
        RecommendationScheduler.enqueueRefresh(this)

        // Keep the direct-stream backend list server-driven and warm its cache
        // before a player or Settings screen needs to render the options.
        appScope.launch {
            SettingsManager.fetchDirectStreamEndpointOptions(this@KiduyuTvApp)
        }

        // Clean up expired cache on app start
        DatabaseManager.cleanExpiredCache()

        // Initialize Firebase Analytics
        FirebaseAnalytics.getInstance(this)

        // Initialize Firebase Realtime Database with persistence
        FirebaseDatabase.getInstance().setPersistenceEnabled(true)

        // Ad-network enablement and Google ad-unit IDs are local. Do not wait
        // for Firebase configuration during application startup.

        // 1. Initialize AuthManager FIRST to restore persisted login from SharedPreferences
        // This ensures isSignedIn and currentUid are populated before Firebase services start
        Log.i("KiduyuTvApp", "Initializing AuthManager...")
        AuthManager.init(this, webClientId = "109926033937-dsl207opc1lsa3fnonim2sfmnc0o9hjk.apps.googleusercontent.com")
        OnlinePresenceManager.install(this)

        // 2. Determine the correct user ID (authenticated UID or device ID)
        // CRITICAL: AuthManager.init() has already restored persisted login and updated StateFlows
        // We can now safely read isSignedIn.value which should reflect the persisted state
        val isSignedIn = AuthManager.isSignedIn.value
        val currentUid = AuthManager.currentUser?.uid ?: AuthManager.currentUid
        val deviceId = SettingsManager(this).getDeviceId()

        val userId = if (isSignedIn && currentUid != null) {
            Log.i("KiduyuTvApp", "User is signed in (persisted login restored). Using UID: $currentUid")
            currentUid
        } else {
            Log.i("KiduyuTvApp", "User not signed in. Using device ID: $deviceId")
            deviceId
        }

        // 3. Initialize FirebaseManager with the correct user ID
        FirebaseManager.init(userId)
        Log.i("KiduyuTvApp", "FirebaseManager initialized with userId: $userId")

        // Initialize Trakt auth state early so persisted sessions are available app-wide.
        TraktAuthManager.init(this)

        // Load stream provider configuration from Firebase, with local fallbacks.
        StreamProviderManager.startFirebaseSync()

        // Confirm MovieBox is enabled before replacing the legacy aggregate
        // direct-stream selection during every application startup.
        appScope.launch {
            runCatching {
                val movieBoxEnabled = ProvidersApi.enabledProviders().any {
                    it.name.equals(SettingsManager.DEFAULT_DIRECT_STREAM_PROVIDER, ignoreCase = true)
                }
                val migrated = SettingsManager(this@KiduyuTvApp)
                    .migrateAggregateDirectStreamProvider(movieBoxEnabled)
                Log.i(
                    "KiduyuTvApp",
                    "Direct-stream default startup check: movieboxEnabled=$movieBoxEnabled, migrated=$migrated"
                )
            }.onFailure { error ->
                Log.w("KiduyuTvApp", "Unable to validate the default direct-stream provider", error)
            }
        }

        // Initialize AndroidApp reference for singleton access
        AndroidApp.instance = this

        // Do not install the app-open observer when the authorized user has
        // opted out; it can otherwise retry ad SDK initialization on resume.
        if (SettingsManager(this).isAdsDisabled()) {
            Log.i("KiduyuTvApp", "Ads are disabled in Settings; app-open ad observer not installed")
        } else {
            // Actual ad requests remain consent-gated and load after SplashActivity.
            AppOpenAdObserver.install(this)
        }

        // Register ActivityLifecycleCallback to track current Activity for dialog display
        registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: android.os.Bundle?) {
                // Not needed for tracking
            }

            override fun onActivityStarted(activity: Activity) {
                // Not needed for tracking
            }

            override fun onActivityResumed(activity: Activity) {
                // Track the current resumed Activity for dialog display
                AndroidApp.setCurrentActivity(activity)
            }

            override fun onActivityPaused(activity: Activity) {
                // Not needed for tracking
            }

            override fun onActivityStopped(activity: Activity) {
                // Clear the current Activity when app goes to background
                if (AndroidApp.getCurrentActivity() === activity) {
                    AndroidApp.setCurrentActivity(null)
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: android.os.Bundle) {
                // Not needed for tracking
            }

            override fun onActivityDestroyed(activity: Activity) {
                // Clear if this was the current Activity
                if (AndroidApp.getCurrentActivity() === activity) {
                    AndroidApp.setCurrentActivity(null)
                }
            }
        })

        // Start network connectivity monitoring
        NetworkConnectivityChecker.startMonitoring(this)

        // Start each app session with a clean log directory so old captures
        // cannot accumulate across launches.
        LogcatManager.clearAllLogs(this)
        LogcatManager.start(this)
    }

    override fun onTerminate() {
        super.onTerminate()

        // Stop network monitoring when app is terminated
        try {
            NetworkConnectivityChecker.stopMonitoring(this)
        } catch (e: Exception) {
            // Log warning
        }
    }

    /**
     * Provides a singleton ImageLoader instance for the entire application.
     * This configuration is moved from MainActivity to ensure consistency
     * and better resource management.
     */
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(SvgDecoder.Factory())
            }
            // Memory cache: 15% of app memory, capped at 50MB
            .memoryCache {
                val maxMemory = Runtime.getRuntime().maxMemory()
                val cacheSize = minOf(
                    (maxMemory * 0.15).toLong(),
                    50 * 1024 * 1024L
                )
                MemoryCache.Builder(this)
                    .maxSizeBytes(cacheSize.toInt())
                    .build()
            }
            // Disk cache: 100MB
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(30 * 1024 * 1024) // Reduced from 100MB to 30MB
                    .build()
            }
            // Remote images (including GitHub SVG country flags) must not use the API
            // client, which injects TMDB authorization and JSON headers into every request.
            .okHttpClient {
                OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .build()
    }
}
