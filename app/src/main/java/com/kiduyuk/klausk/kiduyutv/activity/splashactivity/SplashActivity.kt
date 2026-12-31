package com.kiduyuk.klausk.kiduyutv.activity.splashactivity

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Window
import android.view.WindowManager
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.airbnb.lottie.compose.*
import com.kiduyuk.klausk.kiduyutv.util.AppLocale
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.activity.mainactivity.MainActivity
import com.kiduyuk.klausk.kiduyutv.activity.signin.PhoneSignInActivity
import com.kiduyuk.klausk.kiduyutv.network.NetworkConnectivityChecker
import com.kiduyuk.klausk.kiduyutv.ui.theme.KiduyuTvTheme
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.ApkInfo
import com.kiduyuk.klausk.kiduyutv.util.AppOpenAdObserver
import com.kiduyuk.klausk.kiduyutv.util.AuthManager
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import com.kiduyuk.klausk.kiduyutv.util.FirebaseManager
import com.kiduyuk.klausk.kiduyutv.util.FirebaseSyncManager
import com.kiduyuk.klausk.kiduyutv.util.GitHubCommitSummary
import com.kiduyuk.klausk.kiduyutv.util.InMobiAdManager
import com.kiduyuk.klausk.kiduyutv.util.OnlinePresenceManager
import com.kiduyuk.klausk.kiduyutv.util.QuitDialog
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.StartAppAdManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import com.kiduyuk.klausk.kiduyutv.util.UpdateUtil
import com.kiduyuk.klausk.kiduyutv.util.WortiseAdManager
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

@SuppressLint("CustomSplashScreen")
class SplashActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    private data class GitHubAppUpdate(
        val enabled: Boolean,
        val version: String,
        val updateTitle: String,
        val message: String,
        val downloadUrl: String,
        val buildNumber: Int = -1,
        val tag: String = "",
        val releaseTime: String = "",
        val author: String = "",
        val commits: List<GitHubCommitSummary> = emptyList()
    )

    companion object {
        private const val TAG = "SplashActivity"
        private const val SPLASH_DURATION_MS = 6000
        private const val SYNC_TIMEOUT_MS = 10000L // 10 seconds max for sync
        private const val VERSION_CHECK_TIMEOUT_MS = 5000L // 5 seconds max for version check
    }

    // Compose-observable flags
    private var updateAvailable by mutableStateOf(false)
    private var permissionHandled by mutableStateOf(false)
    private var syncCompleted by mutableStateOf(false)
    private var versionCheckHandled by mutableStateOf(false)
    private var adsConsentHandled by mutableStateOf(false)
    private var adBlockingDnsDetected by mutableStateOf(false)
    private var pendingUpdateDialog by mutableStateOf<GitHubAppUpdate?>(null)
    // Remote version shown in the status chip
    private var currentRemoteVersion by mutableStateOf<String?>(null)

    // Firebase sync state
    private var syncProgress by mutableStateOf(0)
    private var syncMessage by mutableStateOf("")
    private var mainNavigationStarted = false

    // Tracks every dialog shown so onDestroy can safely dismiss them all
    private val activeDialogs = mutableListOf<Dialog>()

    // APK file reference for installation result handling
    private var pendingApkFile: File? = null

    // Version code of the APK being installed (used to detect successful update)
    private var pendingVersionCode: Int = -1

    // Activity result launcher for APK installation
    private val installLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        Log.i(TAG, "Installation result received: ${result.resultCode}")
        // Clear pending file first to avoid processing twice
        pendingApkFile?.let {
            pendingApkFile = null
            pendingVersionCode = -1

            // On modern Android, self-updating kills the process.
            // If we are still here, the update either failed, was cancelled,
            // or we are running on a version that doesn't kill the app immediately.
            // UpdateReceiver.kt handles the successful restart via ACTION_MY_PACKAGE_REPLACED.
            Log.i(TAG, "Return from installation screen. If update was successful, app will restart via UpdateReceiver.")

            // Optional: You can check if version actually changed here for non-killing updates,
            // but for most cases, finishing is safer to allow the receiver to take over.
            finish()
        }
    }

    /**
     * Gets the version code of the currently installed package.
     */
    private fun getInstalledVersionCode(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageManager.getPackageInfo(packageName, 0).longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0).versionCode
            }
        } catch (e: Exception) {
            -1
        }
    }

    /**
     * Restarts the application by launching MainActivity and finishing SplashActivity.
     */
    private fun restartApp() {
        Log.i(TAG, "Restarting application...")
        // Clean up downloaded APK files before restarting
        cleanupDownloadedApk()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intent)
        finish()
    }

    /**
     * Deletes the downloaded APK file to free up storage space.
     */
    private fun cleanupDownloadedApk() {
        try {
            val apkFile = UpdateUtil.getLocalApkFile(this)
            if (apkFile.exists()) {
                val deleted = apkFile.delete()
                Log.i(TAG, "Downloaded APK cleanup: ${if (deleted) "success" else "failed"} - ${apkFile.absolutePath}")
            }
            // Also clear the cached metadata
            clearApkCacheMetadata()
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up APK files", e)
        }
    }

    /**
     * Clears the APK cache metadata from SharedPreferences.
     */
    private fun clearApkCacheMetadata() {
        try {
            val prefs = getSharedPreferences("apk_cache_meta", MODE_PRIVATE)
            prefs.edit().clear().apply()
            Log.i(TAG, "APK cache metadata cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing APK cache metadata", e)
        }
    }

    private fun Dialog.showTracked() {
        activeDialogs.add(this)
        show()
    }

    override fun onDestroy() {
        super.onDestroy()
        activeDialogs.forEach { if (it.isShowing) it.dismiss() }
        activeDialogs.clear()
    }

    // ── Permissions ──────────────────────────────────────────────────────────

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        Log.i(TAG, "Notification permission ${if (isGranted) "granted" else "denied"}")
        requestPhoneLocationPermission()
    }

    private val requestLocationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        Log.i(TAG, "Approximate location permission ${if (isGranted) "granted" else "denied"}")
        if (isGranted) OnlinePresenceManager.refreshCurrentLocationIfAllowed()
        permissionHandled = true
    }

    private fun checkNotificationPermission() {
        when {
            UpdateUtil.isTvDevice(this) -> {
                Log.i(TAG, "TV detected — skipping notification permission request")
                permissionHandled = true
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                if (ContextCompat.checkSelfPermission(
                        this, android.Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    requestPhoneLocationPermission()
                } else {
                    requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            else -> requestPhoneLocationPermission()
        }
    }

    private fun requestPhoneLocationPermission() {
        if (BuildConfig.FLAVOR != "phone" || UpdateUtil.isTvDevice(this)) {
            permissionHandled = true
            return
        }

        val permission = android.Manifest.permission.ACCESS_COARSE_LOCATION
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            OnlinePresenceManager.refreshCurrentLocationIfAllowed()
            permissionHandled = true
        } else {
            requestLocationPermissionLauncher.launch(permission)
        }
    }

    // ── Device detection ──────────────────────────────────────────────────────

    private fun getDeviceTypeString() = if (UpdateUtil.isTvDevice(this)) "TV" else "Phone/Tablet"

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        resetHomeDialogShownFlag()
        val adsDisabledAtStartup = SettingsManager(this).isAdsDisabled()
        if (adsDisabledAtStartup) {
            adsConsentHandled = true
            Log.i(TAG, "Ads are disabled in Settings; skipping consent and ad SDK initialization")
        }

        // ── First: Check if device version matches Firebase app_info ─────────────────
        checkDeviceVersionFromFirebase()

        // Set up the Compose UI first so Compose owns android.R.id.content before
        // any third-party SDK (UMP/ConsentManager, AdManager, Firebase) has a chance
        // to touch the window hierarchy.  Those SDKs can call through to the window
        // manager synchronously on some API levels, which leaves the content ViewGroup
        // in an unexpected state and causes ComponentActivityKt.setContent to NPE on
        // getChildAt(0).  All subsequent init is async / coroutine-based so moving it
        // after setContent has no behavioural effect.
        setContent {
            KiduyuTvTheme {
                Box {
                    SplashScreen(
                        updateAvailable = updateAvailable,
                        permissionHandled = permissionHandled,
                        remoteVersion = currentRemoteVersion,
                        syncCompleted = syncCompleted,
                        adsConsentHandled = adsConsentHandled,
                        syncProgress = syncProgress,
                        syncMessage = syncMessage,
                        adBlockingDnsDetected = adBlockingDnsDetected,
                        onTimeout = {
                            // Navigate to MainActivity regardless of sync status
                            navigateToMain()
                        }
                    )
                    pendingUpdateDialog?.let { update ->
                        UpdateAvailableDialog(
                            update = update,
                            onDownload = {
                                pendingUpdateDialog = null
                                downloadUpdate(update)
                            },
                            onExit = {
                                pendingUpdateDialog = null
                                finishAndRemoveTask()
                            }
                        )
                    }
                }
            }
        }

        // Initialize FirebaseSyncManager and start data sync
        FirebaseSyncManager.init(this)
        startFirebaseSync()

        // Keep the DNS block as a startup gate. The dialog itself is attached
        // to this Activity, but the detection state belongs to the singleton
        // checker and must survive the splash-to-main transition.
        lifecycleScope.launch {
            NetworkConnectivityChecker.networkDiagnostics.collect { diagnostics ->
                adBlockingDnsDetected = diagnostics.isUsingCustomDns
                if (diagnostics.isUsingCustomDns) {
                    NetworkConnectivityChecker.showAdBlockingDnsDialogIfNeeded(this@SplashActivity)
                }
            }
        }

        if (!adsDisabledAtStartup) {
            // Request GDPR consent before initializing ads
            // Initialize all ad networks only after consent is resolved.
            ConsentManager.requestConsent(this) {
                lifecycleScope.launch {
                    val networks = AdsConfigurationManager.awaitLoaded()
                    Log.i(TAG, "Ad startup config: $networks")
                    // Provider priority is Unity, then AdMob, then the rest.
                    if (networks.unity) UnityAdManager.preloadAds(this@SplashActivity)
                    if (networks.admob) {
                        AdManager.initAndAwait(this@SplashActivity) { adsConsentHandled = true }
                    } else {
                        adsConsentHandled = true
                    }
                    if (networks.startIo) StartAppAdManager.preloadAds(this@SplashActivity)
                    if (networks.inmobi) InMobiAdManager.preloadAds(this@SplashActivity)
                    if (networks.wortise) WortiseAdManager.preloadAds(this@SplashActivity)
                }
            }

            // Like the Google samples, initialize immediately if UMP's stored
            // consent from a previous session already permits ad requests.
            if (ConsentManager.canRequestAds(this)) {
                lifecycleScope.launch {
                    val networks = AdsConfigurationManager.awaitLoaded()
                    if (networks.unity) UnityAdManager.preloadAds(this@SplashActivity)
                    if (networks.admob) AdManager.initAndAwait(this@SplashActivity) {}
                    if (networks.inmobi) InMobiAdManager.preloadAds(this@SplashActivity)
                }
            }
        }

        checkForUpdatesFromGitHub()
        checkNotificationPermission()
    }

    private fun resetHomeDialogShownFlag() {
        val dialogPrefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        dialogPrefs.edit()
            .putBoolean("trakt_announcement_shown", false)
            .apply()
    }

    // ── Device Version Check ────────────────────────────────────────────────────

    /**
     * Checks if the device type matches the app version stored in Firebase.
     * If TV device is running phone version (or vice versa), shows QuitDialog.
     *
     * Uses a coroutine + timeout so the splash navigation can proceed if Firebase
     * is slow or unreachable.  Sets [versionCheckHandled] in every terminal branch
     * so [navigateToMain] never races past this check.
     */
    private fun checkDeviceVersionFromFirebase() {
        val isTvDevice = UpdateUtil.isTvDevice(this)
        val expectedVersionKey = if (isTvDevice) "app_type_tv" else "app_type_phone"

        Log.i(TAG, "Checking device version: isTv=$isTvDevice, checking $expectedVersionKey")

        lifecycleScope.launch {
            try {
                val snapshot = withTimeoutOrNull(VERSION_CHECK_TIMEOUT_MS) {
                    FirebaseManager.getFirebaseDatabaseInstance()
                        .getReference("app_config/app_packagenames/$expectedVersionKey")
                        .get()
                        .await()
                }

                if (snapshot == null) {
                    Log.w(TAG, "Version check timed out after ${VERSION_CHECK_TIMEOUT_MS}ms — continuing with splash")
                    Toast.makeText(
                        this@SplashActivity,
                        "Version check unavailable",
                        Toast.LENGTH_SHORT
                    ).show()
                    versionCheckHandled = true
                    return@launch
                }

                // Use runtime packageName (not BuildConfig.APPLICATION_ID) so this
                // matches the dialog message and is robust to build-variant overrides.
                val expectedVersion = snapshot.getValue(String::class.java)
                val currentPackage = packageName

                Log.i(TAG, "Firebase $expectedVersionKey: $expectedVersion, Current package: $currentPackage")

                when {
                    expectedVersion == null -> {
                        Log.w(TAG, "Firebase $expectedVersionKey is missing or not a string — continuing")
                        Toast.makeText(
                            this@SplashActivity,
                            "Version check unavailable",
                            Toast.LENGTH_SHORT
                        ).show()
                        versionCheckHandled = true
                    }
                    expectedVersion != currentPackage -> {
                        Log.w(TAG, "Version mismatch! Expected: $expectedVersion, Current: $currentPackage")
                        // versionCheckHandled is flipped to true inside the dialog
                        // buttons so the splash stays paused until the user decides.
                        showVersionMismatchDialog(isTvDevice, expectedVersion)
                    }
                    else -> {
                        Log.i(TAG, "Version check passed - continuing with splash")
                        versionCheckHandled = true
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch app_info from Firebase", e)
                Toast.makeText(
                    this@SplashActivity,
                    "Version check unavailable",
                    Toast.LENGTH_SHORT
                ).show()
                versionCheckHandled = true
            }
        }
    }

    /**
     * Shows QuitDialog when device version doesn't match Firebase configuration.
     * Sets [versionCheckHandled] in both branches so the splash navigation guard
     * never blocks the user's explicit choice to leave or open the browser.
     */
    private fun showVersionMismatchDialog(isTvDevice: Boolean, expectedVersion: String) {
        val deviceType = if (isTvDevice) "TV" else "phone"
        QuitDialog(
            context = this,
            title = getString(R.string.splash_activity_wrong_app_version),
            message = getString(
                R.string.splash_version_mismatch_message,
                deviceType,
                packageName,
                expectedVersion
            ),
            positiveButtonText = getString(R.string.splash_activity_download),
            negativeButtonText = getString(R.string.no_streams_exit),
            lottieAnimRes = R.raw.exit,
            onNo = {
                versionCheckHandled = true
                finish()
            },
            onYes = {
                versionCheckHandled = true
                openConfiguredUpdateLinkAndExit()
            }
        ).showTracked()
    }

    private fun openConfiguredUpdateLinkAndExit() {
        lifecycleScope.launch {
            val downloadUrl = UpdateUtil.fetchLatestReleaseApkInfoFallback(this@SplashActivity)?.url
                ?: UpdateUtil.fetchBestApkInfo(this@SplashActivity)?.url
                ?: UpdateUtil.fetchLatestTransportApkInfo(this@SplashActivity)?.url
            if (!downloadUrl.isNullOrBlank()) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)))
            } else {
                Toast.makeText(
                    this@SplashActivity,
                    "No compatible download link is available for this device.",
                    Toast.LENGTH_LONG
                ).show()
            }
            finish()
        }
    }

    /**
     * Start Firebase data synchronization in the background.
     * Updates the splash screen with sync progress.
     * Only syncs if the user is logged in.
     */
    private fun startFirebaseSync() {
        // Check if user is logged in
        if (!AuthManager.isSignedIn.value) {
            Log.i(TAG, "User not logged in - skipping Firebase sync")
            syncCompleted = true
            return
        }

        Log.i(TAG, "User logged in - starting Firebase data sync...")
        val displayName = AuthManager.userDisplayName.value ?: "User"
        Toast.makeText(this, getString(R.string.welcome_back_user, displayName), Toast.LENGTH_SHORT).show()
        // Start sync and observe progress
        FirebaseSyncManager.startSync()

        // Observe sync state changes
        lifecycleScope.launch {
            FirebaseSyncManager.syncProgress.collect { progress ->
                syncProgress = progress
            }
        }

        lifecycleScope.launch {
            FirebaseSyncManager.syncMessage.collect { message ->
                syncMessage = message
            }
        }

        lifecycleScope.launch {
            FirebaseSyncManager.syncState.collect { state ->
                when (state) {
                    is FirebaseSyncManager.SyncState.Success -> {
                        Log.i(TAG, "Firebase sync completed with ${state.itemsSynced} items")
                        syncCompleted = true
                    }
                    is FirebaseSyncManager.SyncState.Error -> {
                        Log.w(TAG, "Firebase sync failed: ${state.message}")
                        // Continue anyway - sync failure shouldn't block app startup
                        syncCompleted = true
                    }
                    is FirebaseSyncManager.SyncState.Syncing -> {
                        Log.i(TAG, "Firebase sync in progress...")
                    }
                    is FirebaseSyncManager.SyncState.Idle -> {
                        Log.i(TAG, "Firebase sync idle")
                    }
                }
            }
        }
    }

    /**
     * Navigate to MainActivity and finish this splash screen.
     * Guards against navigation while any blocking condition is still active:
     * an update dialog is open, permissions haven't been resolved, sync is
     * still running, ad consent is pending, or the Firebase device-version check
     * has not completed.
     * The Compose layer also prevents onTimeout() from being called in those
     * states, but this is a second safety net at the Activity level so that
     * even a race-condition early call is silently dropped.
     */
    private fun navigateToMain() {
        if (isFinishing) return

        // Guard: do not navigate while a dialog is open or conditions are unmet
        if (updateAvailable) {
            Log.i(TAG, "Update dialog still active — suppressing navigation")
            return
        }
        if (!permissionHandled) {
            Log.i(TAG, "Permission dialog still active — suppressing navigation")
            return
        }
        if (!syncCompleted) {
            Log.i(TAG, "Firebase sync still in progress — suppressing navigation")
            return
        }
        if (!versionCheckHandled) {
            Log.i(TAG, "Device version check still in progress — suppressing navigation")
            return
        }
        if (!adsConsentHandled) {
            Log.i(TAG, "Ad consent still in progress — suppressing navigation")
            return
        }
        if (adBlockingDnsDetected) {
            Log.i(TAG, "Ad-blocking DNS detected — suppressing navigation")
            NetworkConnectivityChecker.showAdBlockingDnsDialogIfNeeded(this)
            return
        }

        if (mainNavigationStarted) return
        mainNavigationStarted = true

        Log.i(TAG, "Navigating to MainActivity...")
        // AppOpenAdObserver owns foreground app-open opportunities after the
        // initial route. Never stack an app-open ad on the splash transition.
        AppOpenAdObserver.markInitialLaunchComplete()

        if (BuildConfig.FLAVOR == "phone" && !AuthManager.isSignedIn.value) {
            Log.i(TAG, "Phone user is not signed in — opening PhoneSignInActivity")
            startActivity(Intent(this, PhoneSignInActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            })
            finish()
            return
        }

        openMainActivity()
    }

    private fun openMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intent)
        finish()
    }

    // ── GitHub app update check ───────────────────────────────────────────────

    private fun checkForUpdatesFromGitHub() {
        lifecycleScope.launch {
            Log.i(TAG, "Fetching latest GitHub release for ${getDeviceTypeString()} device...")
            val githubUpdate = withTimeoutOrNull(VERSION_CHECK_TIMEOUT_MS) {
                fetchGitHubUpdateFallback()
            }

            if (githubUpdate == null) {
                Log.w(TAG, "GitHub latest release check timed out or failed")
                versionCheckHandled = true
                return@launch
            }

            if (!isRemoteVersionHigherThanLocal(githubUpdate.version)) {
                Log.i(
                    TAG,
                    "GitHub release ${githubUpdate.version} is not newer than the installed version; continuing"
                )
                versionCheckHandled = true
                return@launch
            }

            Log.i(TAG, "GitHub release ${githubUpdate.version} is newer; showing update dialog")
            showUpdatePrompt(githubUpdate)
        }
    }

    /**
     * Builds the update-dialog model from the latest
     * compatible GitHub APK. The actual download path will perform its normal
     * GitHub asset lookup again, while this URL provides a non-empty source
     * for the fallback model and diagnostics.
     */
    private suspend fun fetchGitHubUpdateFallback(): GitHubAppUpdate? {
        return coroutineScope {
            val apkInfoDeferred = async {
                UpdateUtil.fetchLatestReleaseApkInfoFallback(this@SplashActivity)
                    ?: UpdateUtil.fetchBestApkInfo(this@SplashActivity)
                    ?: UpdateUtil.fetchLatestTransportApkInfo(this@SplashActivity)
            }
            val metadataDeferred = async { UpdateUtil.fetchLatestReleaseMetadata() }
            val apkInfo = apkInfoDeferred.await() ?: return@coroutineScope null
            val version = apkInfo.version?.trim().orEmpty()
            if (version.isBlank() || apkInfo.url.isBlank()) {
                Log.w(TAG, "GitHub latest compatible APK is missing version or download URL")
                return@coroutineScope null
            }

            val metadata = metadataDeferred.await()
            GitHubAppUpdate(
                enabled = true,
                version = version,
                updateTitle = metadata?.title ?: "Update available",
                message = metadata?.notes.orEmpty().ifBlank {
                    if (metadata?.commits.isNullOrEmpty()) {
                        "A newer ${getDeviceTypeString()} version is available."
                    } else {
                        ""
                    }
                },
                downloadUrl = apkInfo.url,
                buildNumber = apkInfo.buildNumber,
                tag = metadata?.tag.orEmpty().ifBlank { "v$version" },
                releaseTime = metadata?.publishedAt.orEmpty(),
                author = metadata?.author.orEmpty(),
                commits = metadata?.commits.orEmpty()
            )
        }
    }

    private fun showUpdatePrompt(update: GitHubAppUpdate) {
        currentRemoteVersion = update.version.takeIf { it.isNotBlank() }
        updateAvailable = true
        showUpdateDialog(update)
    }

    /**
     * Returns true when the base part of the installed APK's `versionName`
     * (e.g. "1.1.71" — the flavor suffix "-phone" / "-tv" added at build time
     * is stripped) exactly matches the remote version string from GitHub.
     *
     * Empty / blank inputs on either side never match, so a misconfigured
     * malformed release tag will not silently suppress the dialog.
     */
    private fun isLocalVersionMatchingRemote(remoteVersion: String): Boolean {
        val remote = remoteVersion.trim()
        if (remote.isBlank()) return false
        val local = try {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        } catch (e: Exception) {
            ""
        }
        if (local.isBlank()) return false
        // Strip flavor suffix added by productFlavors in app/build.gradle.
        val localBase = local.substringBefore("-").trim()
        return localBase.equals(remote, ignoreCase = true)
    }

    /**
     * Returns true when the remote GitHub version is strictly higher than
     * the locally installed version. Both versions are compared as semantic
     * version numbers (MAJOR.MINOR.PATCH).
     *
     * If either version cannot be parsed, the function returns true so that
     * the update dialog is shown as a safe fallback.
     */
    private fun isRemoteVersionHigherThanLocal(remoteVersion: String): Boolean {
        val remote = remoteVersion.trim()
        if (remote.isBlank()) return true // can't verify — show dialog
        val localFull = try {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        } catch (e: Exception) {
            ""
        }
        if (localFull.isBlank()) return true // can't verify — show dialog
        val localBase = localFull.substringBefore("-").trim()
        if (localBase.isBlank()) return true

        val remoteParts = remote.split(".").mapNotNull { it.toIntOrNull() }
        val localParts = localBase.split(".").mapNotNull { it.toIntOrNull() }

        // If either version is unparseable, fall back to showing the dialog
        if (remoteParts.isEmpty() || localParts.isEmpty()) return true

        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = if (i < remoteParts.size) remoteParts[i] else 0
            val l = if (i < localParts.size) localParts[i] else 0
            if (r > l) return true
            if (r < l) return false
        }
        // They are equal
        return false
    }

    // ── Dialogs ───────────────────────────────────────────────────────────────

    private fun showUpdateDialog(update: GitHubAppUpdate) {
        pendingUpdateDialog = update
    }

    private fun openCommitUrl(url: String) {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
        if (uri.scheme != "https" && uri.scheme != "http") return
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }.onFailure { error ->
            Log.w(TAG, "Unable to open commit URL", error)
        }
    }

    private fun cleanReleaseNotes(notes: String): String {
        val lines = notes.lines()
        val commitMarker = "github.com/kiduyu-klaus/KiduyuTv_final/commit/"
        return lines.filterIndexed { index, line ->
            val isCommitLine = line.contains(commitMarker, ignoreCase = true)
            val isCommitBullet = line.trim() in listOf("-", "*") &&
                lines.getOrNull(index + 1)?.contains(commitMarker, ignoreCase = true) == true
            !isCommitLine && !isCommitBullet
        }.joinToString("\n").trim()
    }

    private fun downloadUpdate(githubUpdate: GitHubAppUpdate? = null) {
        lifecycleScope.launch {
            val configuredApk = githubUpdate
                ?.takeIf { UpdateUtil.isApkUrlCompatible(this@SplashActivity, it.downloadUrl) }
                ?.let { UpdateUtil.apkInfoFromUrl(it.downloadUrl, it.version) }
            val apkInfo = configuredApk
                ?: UpdateUtil.fetchBestApkInfo(this@SplashActivity)
                ?: UpdateUtil.fetchLatestReleaseApkInfoFallback(this@SplashActivity)
                ?: UpdateUtil.fetchLatestTransportApkInfo(this@SplashActivity)
            if (apkInfo == null) {
                Log.e(TAG, "No release APK matches this device type and ABI, including fallback lookup")
                Toast.makeText(
                    this@SplashActivity,
                    "No compatible update APK is available for this device.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            val localFile = UpdateUtil.getLocalApkFile(this@SplashActivity)
            when {
                UpdateUtil.isLocalApkValid(this@SplashActivity, apkInfo) -> {
                    Log.i(TAG, "Valid cached compatible APK found, skipping download")
                    showInstallPrompt(localFile, apkInfo)
                }
                else -> {
                    if (localFile.exists()) {
                        localFile.delete()
                        Log.i(TAG, "Deleted stale cached APK")
                    }
                    downloadAndInstallApk(apkInfo)
                }
            }
        }
    }

    private fun downloadAndInstallApk(apkInfo: ApkInfo) {
        val progressDialog = Dialog(this).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(R.layout.dialog_update_download)
            setCancelable(false)
            window?.apply {
                setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                attributes = attributes.apply { dimAmount = 0.72f }
            }
        }
        val statusText = progressDialog.findViewById<TextView>(R.id.updateStatus)
        val percentageText = progressDialog.findViewById<TextView>(R.id.updatePercentage)
        val fileNameText = progressDialog.findViewById<TextView>(R.id.updateFileName)
        val versionInfoText = progressDialog.findViewById<TextView>(R.id.updateVersionInfo)
        val progressBar = progressDialog.findViewById<ProgressBar>(R.id.updateProgress)

        fileNameText.text = apkInfo.fileName
        versionInfoText.text = if (apkInfo.buildNumber > 0) {
            "${getDeviceTypeString()} version • Build ${apkInfo.buildNumber}"
        } else {
            "${getDeviceTypeString()} version • Latest build"
        }
        progressDialog.setOnShowListener {
            val maxWidth = (560 * resources.displayMetrics.density).toInt()
            val availableWidth = (resources.displayMetrics.widthPixels * 0.92f).toInt()
            progressDialog.window?.setLayout(
                minOf(maxWidth, availableWidth),
                WindowManager.LayoutParams.WRAP_CONTENT
            )
        }
        progressDialog.showTracked()

        lifecycleScope.launch {
            val apkFile = UpdateUtil.downloadApk(this@SplashActivity, apkInfo) { pct, fileName ->
                progressBar.progress = pct
                statusText.text = if (pct < 100) "Downloading update…" else "Download complete"
                percentageText.text = getString(R.string.progress_percent, pct)
                if (fileNameText.text != fileName) fileNameText.text = fileName
            }

            progressDialog.dismiss()
            activeDialogs.remove(progressDialog)

            if (apkFile != null) {
                UpdateUtil.saveDownloadedApkMeta(this@SplashActivity, apkInfo)
                showInstallPrompt(apkFile, apkInfo)
            } else {
                QuitDialog(
                    context = this@SplashActivity,
                    title = getString(R.string.splash_activity_download_failed),
                    message = getString(R.string.splash_activity_could_not_download_the_update_nplease_check),
                    positiveButtonText = getString(R.string.no_streams_retry),
                    negativeButtonText = getString(R.string.no_streams_exit),
                    lottieAnimRes = R.raw.exit,
                    onYes = { downloadAndInstallApk(apkInfo) },
                    onNo = { finish() }
                ).showTracked()
            }
        }
    }

    private fun showInstallPrompt(apkFile: File, apkInfo: ApkInfo) {
        // Extract version code from the APK being installed
        val versionCode = extractVersionCodeFromFileName(apkInfo.fileName)

        QuitDialog(
            context = this,
            title = getString(R.string.splash_activity_download_complete),
            message = getString(R.string.splash_download_complete_message, apkInfo.fileName),
            positiveButtonText = getString(R.string.splash_activity_install),
            negativeButtonText = getString(R.string.no_streams_exit),
            lottieAnimRes = R.raw.splash_loading,
            onYes = {
                // Store the APK file reference for result handling
                pendingApkFile = apkFile

                // Check permission and launch installation
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (packageManager.canRequestPackageInstalls()) {
                        launchInstallation(apkFile, versionCode)
                    } else {
                        showPermissionDialog(apkFile)
                    }
                } else {
                    launchInstallation(apkFile, versionCode)
                }
            },
            onNo = { finish() }
        ).showTracked()
    }

    /**
     * Extracts the version code (build number) from the APK filename.
     * Example: "KiduyuTV-phone-release-1.1.76-phone-tv-build383.apk" -> 383
     */
    private fun extractVersionCodeFromFileName(fileName: String): Int {
        val buildPattern = Regex("build(\\d+)")
        return buildPattern.find(fileName)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
    }

    /**
     * Launches the APK installation intent using Activity Result API.
     */
    private fun launchInstallation(apkFile: File, versionCode: Int = -1) {
        // Store the expected version code for result verification
        pendingVersionCode = versionCode

        val installIntent = UpdateUtil.getInstallIntent(this, apkFile)
        if (installIntent != null) {
            AppOpenAdObserver.suppressForExternalActivity()
            installLauncher.launch(installIntent)
        } else {
            // Fallback to direct installation if intent creation fails
            UpdateUtil.installApk(this, apkFile)
            // For fallback, we rely on UpdateReceiver or user interaction
            Log.w(TAG, "Using fallback install method, app should restart via UpdateReceiver on success")
            finish()
        }
    }

    private fun showPermissionDialog(apkFile: File, versionCode: Int = -1) {
        QuitDialog(
            context = this,
            title = getString(R.string.splash_activity_permission_required),
            message = getString(R.string.splash_activity_to_install_the_update_kiduyu_tv_needs),
            positiveButtonText = getString(R.string.settings),
            negativeButtonText = getString(R.string.no_streams_exit),
            lottieAnimRes = R.raw.exit,
            onNo = { finish() },
            onYes = {
                // Store the APK file and version code before opening settings
                pendingApkFile = apkFile
                pendingVersionCode = versionCode
                UpdateUtil.openInstallPermissionSettings(this)
                // Don't finish - we'll check permission when user returns
            }
        ).showTracked()
    }

    override fun onResume() {
        super.onResume()
        // Check if we returned from settings and now have permission
        pendingApkFile?.let { apkFile ->
            val expectedVersion = pendingVersionCode
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                packageManager.canRequestPackageInstalls()) {
                Log.i(TAG, "Permission granted after returning from settings, launching installation")
                // Clear pending file first to avoid recursion
                pendingApkFile = null
                // Dismiss any active dialogs before launching installation
                activeDialogs.forEach { if (it.isShowing) it.dismiss() }
                activeDialogs.clear()
                // Launch installation with expected version
                launchInstallation(apkFile, expectedVersion)
            }
        }
    }

    // ── Composable ────────────────────────────────────────────────────────────

    @Composable
    private fun UpdateAvailableDialog(
        update: GitHubAppUpdate,
        onDownload: () -> Unit,
        onExit: () -> Unit
    ) {
        val isTv = UpdateUtil.isTvDevice(this)
        val downloadFocusRequester = remember { FocusRequester() }
        val notes = cleanReleaseNotes(update.message).ifBlank {
            if (update.commits.isEmpty()) "No release notes were provided." else ""
        }
        val releaseTime = update.releaseTime
            .replace("T", " ")
            .replace(Regex("\\.\\d+Z$"), " UTC")
            .replace("Z", " UTC")
            .ifBlank { "Unknown time" }
        val installedVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        } catch (_: Exception) { "Unknown" }

        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            // A TV window is only a few hundred dp tall at 2x density, so the size
            // needs a dp cap on top of the fraction: a fraction alone nearly fills
            // the screen and leaves the dialog floating in empty space.
            val screen = LocalConfiguration.current
            val dialogWidth = if (isTv) {
                (screen.screenWidthDp * 0.72f).dp.coerceAtMost(700.dp)
            } else {
                (screen.screenWidthDp * 0.94f).dp
            }
            val dialogMaxHeight = if (isTv) {
                (screen.screenHeightDp * 0.74f).dp.coerceAtMost(400.dp)
            } else {
                680.dp
            }
            Surface(
                modifier = Modifier
                    .width(dialogWidth)
                    .heightIn(max = dialogMaxHeight),
                shape = RoundedCornerShape(if (isTv) 24.dp else 28.dp),
                color = Color(0xFF261E21),
                tonalElevation = 8.dp
            ) {
                val contentModifier = Modifier.padding(20.dp)
                if (isTv) {
                    Row(contentModifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        UpdateSummary(
                            update = update,
                            installedVersion = installedVersion,
                            releaseTime = releaseTime,
                            downloadFocusRequester = downloadFocusRequester,
                            onDownload = onDownload,
                            onExit = onExit,
                            modifier = Modifier.weight(2f),
                            compact = true
                        )
                        UpdateNotes(
                            update = update,
                            notes = notes,
                            modifier = Modifier.weight(3f),
                            compact = true
                        )
                    }
                    LaunchedEffect(Unit) { downloadFocusRequester.requestFocus() }
                } else {
                    Column(contentModifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        UpdateHeader(update, releaseTime)
                        UpdateChips(update, installedVersion)
                        UpdateNotes(update, notes, Modifier.weight(1f))
                        UpdateActions(downloadFocusRequester, onDownload, onExit)
                    }
                }
            }
        }
    }

    @Composable
    private fun UpdateSummary(
        update: GitHubAppUpdate,
        installedVersion: String,
        releaseTime: String,
        downloadFocusRequester: FocusRequester,
        onDownload: () -> Unit,
        onExit: () -> Unit,
        modifier: Modifier,
        compact: Boolean = false
    ) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)) {
            UpdateHeader(update, releaseTime, compact)
            UpdateChips(update, installedVersion, compact)
            Spacer(Modifier.weight(1f))
            UpdateActions(downloadFocusRequester, onDownload, onExit, compact)
        }
    }

    @Composable
    private fun UpdateHeader(
        update: GitHubAppUpdate,
        releaseTime: String,
        compact: Boolean = false
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
        ) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher11),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(if (compact) 44.dp else 52.dp).clip(RoundedCornerShape(14.dp))
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = update.updateTitle.ifBlank { "Update available" },
                    color = Color(0xFFF7EEF0),
                    fontSize = if (compact) 17.sp else 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "A newer ${getDeviceTypeString()} version is available • ${update.author.ifBlank { "unknown" }} • $releaseTime",
                    color = Color(0xFFC3B3B7),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    @Composable
    private fun UpdateChips(
        update: GitHubAppUpdate,
        installedVersion: String,
        compact: Boolean = false
    ) {
        if (compact) {
            // One weighted row keeps every chip inside the narrower TV column;
            // the author and tag rows repeat what the subtitle already says.
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                UpdateChip(Icons.Default.Tag, "v${update.version}", Modifier.weight(1f), compact = true)
                if (update.buildNumber > 0) {
                    UpdateChip(
                        Icons.Default.Build,
                        "Build ${update.buildNumber}",
                        Modifier.weight(1f),
                        compact = true
                    )
                }
                UpdateChip(
                    Icons.Default.Close,
                    "Installed: ${installedVersion.substringBefore("-")}",
                    Modifier.weight(1f),
                    compact = true
                )
            }
            return
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            UpdateChip(Icons.Default.Tag, "v${update.version}")
            if (update.buildNumber > 0) UpdateChip(Icons.Default.Build, "Build ${update.buildNumber}")
            UpdateChip(Icons.Default.Close, "Installed: ${installedVersion.substringBefore("-")}")
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            UpdateChip(Icons.Default.Person, update.author.ifBlank { "unknown" })
            UpdateChip(Icons.Default.AccessTime, update.tag.ifBlank { "latest" })
        }
    }

    @Composable
    private fun UpdateChip(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        text: String,
        modifier: Modifier = Modifier,
        compact: Boolean = false
    ) {
        Surface(color = Color(0xFF32282C), shape = RoundedCornerShape(10.dp), modifier = modifier) {
            if (compact) {
                Row(
                    Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        icon,
                        null,
                        tint = Color(0xFFFF5A63),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text,
                        color = Color(0xFFF7EEF0),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(min = 78.dp, max = 116.dp)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        icon,
                        null,
                        tint = Color(0xFFFF5A63),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text,
                        color = Color(0xFFF7EEF0),
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    @Composable
    private fun UpdateNotes(
        update: GitHubAppUpdate,
        notes: String,
        modifier: Modifier,
        compact: Boolean = false
    ) {
        Column(
            modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0x66000000))
                .verticalScroll(rememberScrollState())
                .focusable()
                .padding(if (compact) 12.dp else 14.dp)
        ) {
            Text(
                text = update.updateTitle,
                color = Color(0xFFF7EEF0),
                fontSize = if (compact) 15.sp else 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.update_tag_release_notes, update.tag.ifBlank { getString(R.string.update_tag_latest) }),
                color = Color(0xFFC3B3B7),
                fontSize = 12.sp
            )
            if (notes.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(notes, color = Color(0xFFF7EEF0), style = MaterialTheme.typography.bodyMedium)
            }
            update.commits.forEach { commit ->
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("•", color = Color(0xFFF7EEF0), fontSize = 15.sp)
                    CommitButton(commit.sha, commit.url) { openCommitUrl(commit.url) }
                    Text(
                        text = if (commit.author.isBlank()) {
                            commit.message
                        } else {
                            "${commit.message} @${commit.author}"
                        },
                        color = Color(0xFFF7EEF0),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    @Composable
    private fun CommitButton(sha: String, url: String, onClick: () -> Unit) {
        var focused by remember { mutableStateOf(false) }
        Surface(
            color = if (focused) Color(0xFFE50914) else Color(0xFF32282C),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .focusable()
                .onFocusChanged { focused = it.isFocused }
                .clickable(enabled = url.isNotBlank(), onClick = onClick)
        ) {
            Text(
                text = sha.ifBlank { "commit" },
                color = Color(0xFFF7EEF0),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
    }

    @Composable
    private fun UpdateActions(
        downloadFocusRequester: FocusRequester,
        onDownload: () -> Unit,
        onExit: () -> Unit,
        compact: Boolean = false
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onExit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF32282C),
                        contentColor = Color(0xFFF7EEF0)
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.weight(0.8f).height(if (compact) 42.dp else 48.dp)
                ) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(if (compact) 16.dp else 18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.no_streams_exit), maxLines = 1, fontSize = if (compact) 13.sp else 14.sp)
                }
                Button(
                    onClick = onDownload,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE50914),
                        contentColor = Color.White,
                        disabledContentColor = Color(0xFFC3B3B7)
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(if (compact) 42.dp else 48.dp)
                        .focusRequester(downloadFocusRequester)
                ) {
                    Icon(
                        Icons.Default.Download,
                        null,
                        modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.splash_activity_download),
                        maxLines = 1,
                        fontSize = if (compact) 13.sp else 14.sp
                    )
                }
            }
        }
    }

    @Composable
    fun SplashScreen(
        updateAvailable: Boolean,
        permissionHandled: Boolean,
        remoteVersion: String?,
        syncCompleted: Boolean,
        adsConsentHandled: Boolean,
        syncProgress: Int,
        syncMessage: String,
        adBlockingDnsDetected: Boolean,
        onTimeout: () -> Unit
    ) {
        // Progress pauses while startup gates are pending.
        val isPaused = updateAvailable || !permissionHandled || !syncCompleted ||
            !versionCheckHandled || !adsConsentHandled || adBlockingDnsDetected

        val barProgress = remember { Animatable(0f) }

        LaunchedEffect(isPaused) {
            if (isPaused) {
                barProgress.stop()
            } else {
                // If the bar already completed while we were paused (e.g. the update
                // dialog was open for a long time), do NOT call onTimeout() immediately.
                // That would navigate to MainActivity before the dialog has fully
                // dismissed.  Instead we bail out — the progress bar stays at 1f and
                // the user sees the splash for a brief extra moment until the Activity-
                // level guard in navigateToMain() is also clear.
                if (barProgress.value >= 1f) return@LaunchedEffect

                val remainingMs = ((1f - barProgress.value) * SPLASH_DURATION_MS)
                    .toInt().coerceAtLeast(100)
                barProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
                )
                onTimeout()
            }
        }

        // Fade the whole screen in on mount
        val screenAlpha = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            screenAlpha.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        }

        // Lottie loading animation
        val lottieComposition by rememberLottieComposition(
            LottieCompositionSpec.RawRes(R.raw.splash_loading)
        )
        val lottieProgress by animateLottieCompositionAsState(
            composition = lottieComposition,
            iterations = LottieConstants.IterateForever
        )

        val (statusLabel, statusColor) = when {
            updateAvailable && remoteVersion != null ->
                "Update available: v$remoteVersion" to Color(0xFFFF4D57)
            updateAvailable ->
                "Update available" to Color(0xFFFF4D57)
            !permissionHandled ->
                "Requesting permissions..." to Color(0xFFBFC6D1)
            !versionCheckHandled ->
                "Verifying app version..." to Color(0xFFBFC6D1)
            !adsConsentHandled ->
                "Preparing ads..." to Color(0xFFBFC6D1)
            !syncCompleted ->
                "Syncing data..." to Color(0xFFBFC6D1)
            else ->
                "Opening KiduyuTV" to Color(0xFFBFC6D1)
        }
        val syncStatus = if (!syncCompleted && syncMessage.isNotBlank()) {
            val progress = syncProgress.coerceIn(0, 100)
            if (progress > 0) "$syncMessage $progress%" else syncMessage
        } else {
            null
        }
        val configuration = LocalConfiguration.current
        val compactHeight = configuration.screenHeightDp < 600
        val logoContainerSize = if (compactHeight) 92.dp else 118.dp
        val logoSize = if (compactHeight) 70.dp else 92.dp
        val brandTextSize = if (compactHeight) 36.sp else 44.sp
        val loadingSize = if (compactHeight) 64.dp else 84.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF050505),
                            Color(0xFF11151A),
                            Color(0xFF050505)
                        )
                    )
                )
                .alpha(screenAlpha.value)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 150.dp, y = (-170).dp)
                    .size(430.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x33E50914), Color.Transparent)
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxHeight()
                    .width(5.dp)
                    .background(Color(0xFFE50914))
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(horizontal = 30.dp, vertical = 26.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC1A1D22),
                    tonalElevation = 6.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = 0.10f)
                    )
                ) {
                    Text(
                        text = stringResource(R.string.version_short, BuildConfig.VERSION_NAME),
                        color = Color(0xFF9AA3AE),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    modifier = Modifier
                        .size(logoContainerSize),
                    shape = RoundedCornerShape(if (compactHeight) 24.dp else 32.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1D22)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = 0.12f)
                    )
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.mipmap.ic_launcher11),
                            contentDescription = stringResource(R.string.splash_activity_kiduyutv_icon),
                            modifier = Modifier
                                .size(logoSize)
                                .clip(RoundedCornerShape(if (compactHeight) 18.dp else 24.dp))
                        )
                    }
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = stringResource(R.string.splash_activity_kiduyu),
                        color = Color.White,
                        fontSize = brandTextSize,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.sp
                    )
                    Text(
                        text = stringResource(R.string.splash_activity_tv),
                        color = Color(0xFFE50914),
                        fontSize = brandTextSize,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.sp
                    )
                }

                Text(
                    text = stringResource(R.string.splash_activity_streaming_simplified),
                    color = Color(0xFF8F98A3),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )

                LottieAnimation(
                    composition = lottieComposition,
                    progress = { lottieProgress },
                    modifier = Modifier.size(loadingSize)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(horizontal = 30.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                syncStatus?.let { label ->
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 600.dp),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Color.White.copy(alpha = 0.08f)
                        )
                    ) {
                        Text(
                            text = label,
                            color = Color(0xFF9AA3AE),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xE6111419)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = 0.10f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )

                        LinearProgressIndicator(
                            progress = { barProgress.value },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = Color(0xFFE50914),
                            trackColor = Color(0xFF2B3037)
                        )
                    }
                }
            }
        }
    }
}
