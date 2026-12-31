package com.kiduyuk.klausk.kiduyutv.activity.mainactivity

import android.Manifest
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.kiduyuk.klausk.kiduyutv.util.AppLocale
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.network.AndroidApp
import com.kiduyuk.klausk.kiduyutv.network.NetworkConnectivityChecker
import com.kiduyuk.klausk.kiduyutv.network.NetworkConnectivityObserver
import com.kiduyuk.klausk.kiduyutv.network.NetworkState
import com.kiduyuk.klausk.kiduyutv.network.NetworkStateDialog
import com.kiduyuk.klausk.kiduyutv.ui.components.KiduyuTvTermsDialog
import com.kiduyuk.klausk.kiduyutv.ui.components.MobileKiduyuTvTermsDialog
import com.kiduyuk.klausk.kiduyutv.ui.components.TraktAnnouncementDialog
import com.kiduyuk.klausk.kiduyutv.ui.navigation.MobileNavGraph
import com.kiduyuk.klausk.kiduyutv.ui.navigation.NavGraph
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.KiduyuTvTheme
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import com.kiduyuk.klausk.kiduyutv.util.InMobiAdManager
import com.kiduyuk.klausk.kiduyutv.util.InterstitialFallbackDispatcher
import com.kiduyuk.klausk.kiduyutv.util.QuitDialog
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.StartAppAdManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import com.kiduyuk.klausk.kiduyutv.util.WortiseAdManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    private var startDestination = Screen.Home.route
    private var finishWhenRootIsPopped = false

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (!allGranted) {
            showPermissionDeniedDialog()
        }
    }

    /**
     * Re-attaches the DNS-block warning after SplashActivity is replaced.
     * Dialog windows are Activity-owned, while the detection state is global.
     */
    override fun onResume() {
        super.onResume()
        NetworkConnectivityChecker.showAdBlockingDnsDialogIfNeeded(this)
    }

    @androidx.media3.common.util.UnstableApi
    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        startDestination = intent.getStringExtra(EXTRA_START_DESTINATION)
            ?.takeIf { it == Screen.Settings.route }
            ?: Screen.Home.route
        finishWhenRootIsPopped = intent.getBooleanExtra(EXTRA_FINISH_ON_ROOT_BACK, false)

        // Set this Activity as the current Activity for dialog display
        AndroidApp.setCurrentActivity(this)

        // SplashActivity initializes ads only during the initial startup flow.
        // Re-run the consent-gated initialization/preload path for a fresh
        // MainActivity after the app has been backgrounded or recreated.
        reinitializeAdsForLaunch()

        // Note: DatabaseManager and MyListManager are now initialized in KiduyuTvApp

        checkAndRequestStoragePermissions()

        // Perform initial network check to prevent crashes during eager repository initialization
        val initialNetworkState = NetworkConnectivityChecker.networkState.value
        if (initialNetworkState is NetworkState.NotConnected || initialNetworkState is NetworkState.ConnectedNoInternet) {
            NetworkStateDialog.showIfNeeded(this, initialNetworkState) {
                // Retry: force refresh and check again
                NetworkConnectivityChecker.forceRefresh(this)
            }
        }

        setContent {
            KiduyuTvTheme {
                val navController = rememberNavController()
                var currentRoute by remember { mutableStateOf(startDestination) }
                var hasReceivedInitialDestination by remember { mutableStateOf(false) }
                var suppressNextDestinationInterstitial by remember { mutableStateOf(false) }
                val appPrefs = remember {
                    getSharedPreferences("app_prefs", MODE_PRIVATE)
                }
                var homeDialogFinished by remember { mutableStateOf(false) }
                var termsAccepted by remember {
                    mutableStateOf(appPrefs.getBoolean("kiduyutv_terms_accepted", false))
                }

                // Every in-app destination change is a standard interstitial
                // opportunity. The initial route is excluded, and the shared
                // policy enforces the two-minute cross-network cooldown.
                LaunchedEffect(navController) {
                    navController.currentBackStackEntryFlow.collect { entry ->
                        currentRoute = entry.destination.route ?: Screen.Home.route
                        when {
                            !hasReceivedInitialDestination -> {
                                hasReceivedInitialDestination = true
                            }
                            suppressNextDestinationInterstitial -> {
                                suppressNextDestinationInterstitial = false
                            }
                            else -> {
                                InterstitialFallbackDispatcher.show(
                                    activity = this@MainActivity,
                                    placement = InterstitialFallbackDispatcher.Placement.CONTENT_TRANSITION,
                                    onDismissed = {}
                                )
                            }
                        }
                    }
                }

                // Handle deep-linking from notifications
                LaunchedEffect(navController) {
                    handleNotificationIntent(navController)
                }

                // Handle back press for exit confirmation
                DisposableEffect(navController) {
                    val callback = object : OnBackPressedCallback(true) {
                        override fun handleOnBackPressed() {
                            // Show before a system-level Back transition. Compose
                            // BackHandlers that pop directly are covered by the
                            // destination observer above.
                            if (navController.previousBackStackEntry != null) {
                                suppressNextDestinationInterstitial = true
                                InterstitialFallbackDispatcher.show(
                                    activity = this@MainActivity,
                                    placement = InterstitialFallbackDispatcher.Placement.CONTENT_TRANSITION,
                                    onDismissed = { navController.popBackStack() }
                                )
                            } else if (finishWhenRootIsPopped) {
                                // DirectStreamActivity opens Settings in a separate task entry so
                                // leaving Settings returns to the still-open player instead of
                                // presenting an exit prompt from this transient MainActivity.
                                InterstitialFallbackDispatcher.show(
                                    activity = this@MainActivity,
                                    placement = InterstitialFallbackDispatcher.Placement.CONTENT_TRANSITION,
                                    onDismissed = { finish() }
                                )
                            } else {
                                InterstitialFallbackDispatcher.show(
                                    activity = this@MainActivity,
                                    placement = InterstitialFallbackDispatcher.Placement.CONTENT_TRANSITION,
                                    onDismissed = { showExitConfirmationDialog() }
                                )
                            }
                        }
                    }
                    onBackPressedDispatcher.addCallback(callback)
                    onDispose { callback.remove() }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BackgroundDark)
                ) {
                    // Network connectivity observer at root level
                    NetworkConnectivityObserver()

                    val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
                    val isTv = uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION

                    if (isTv) {
                        NavGraph(
                            navController = navController,
                            startDestination = startDestination,
                            onRootBack = {
                                InterstitialFallbackDispatcher.show(
                                    activity = this@MainActivity,
                                    placement = InterstitialFallbackDispatcher.Placement.CONTENT_TRANSITION,
                                    onDismissed = {
                                        if (finishWhenRootIsPopped) finish()
                                        else showExitConfirmationDialog()
                                    }
                                )
                            }
                        )
                    } else {
                        MobileNavGraph(
                            navController = navController,
                            startDestination = startDestination,
                            onRootBack = {
                                InterstitialFallbackDispatcher.show(
                                    activity = this@MainActivity,
                                    placement = InterstitialFallbackDispatcher.Placement.CONTENT_TRANSITION,
                                    onDismissed = {
                                        if (finishWhenRootIsPopped) finish()
                                        else showExitConfirmationDialog()
                                    }
                                )
                            }
                        )
                    }

                    if (currentRoute == Screen.Home.route) {
                        // Keep startup modals serialized: the terms dialog is
                        // composed only after the home announcement finishes.
                        TraktAnnouncementDialog(
                            onFinished = { homeDialogFinished = true }
                        )
                        if (homeDialogFinished && !termsAccepted) {
                            val onTermsAccepted = {
                                appPrefs.edit()
                                    .putBoolean("kiduyutv_terms_accepted", true)
                                    .apply()
                                termsAccepted = true
                            }
                            if (isTv) {
                                KiduyuTvTermsDialog(onAccepted = onTermsAccepted)
                            } else {
                                MobileKiduyuTvTermsDialog(onAccepted = onTermsAccepted)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun reinitializeAdsForLaunch() {
        if (SettingsManager(this).isAdsDisabled() || !ConsentManager.canRequestAds(this)) {
            return
        }

        lifecycleScope.launch {
            val networks = AdsConfigurationManager.awaitLoaded()
            // Provider priority is Unity, then AdMob, then the rest.
            if (networks.unity) UnityAdManager.preloadAds(this@MainActivity)
            if (networks.admob) {
                AdManager.retryInitIfEligible(this@MainActivity)
                AdManager.preloadInterstitial(this@MainActivity)
                AdManager.preloadRewarded(this@MainActivity)
                AdManager.preloadRewardedInterstitial(this@MainActivity)
                AdManager.preloadAppOpen(this@MainActivity)
            }
            if (networks.startIo) StartAppAdManager.preloadAds(this@MainActivity)
            if (networks.inmobi) InMobiAdManager.preloadAds(this@MainActivity)
            if (networks.wortise) WortiseAdManager.preloadAds(this@MainActivity)
        }
    }

    /**
     * Handles navigation when the app is opened via a notification deep-link.
     */
    private fun handleNotificationIntent(navController: NavHostController) {
        val mediaId = intent.getIntExtra("NOTIFICATION_MEDIA_ID", -1)
        val mediaType = intent.getStringExtra("NOTIFICATION_MEDIA_TYPE")

        if (mediaId != -1 && mediaType != null) {
            val route = when (mediaType) {
                "movie" -> Screen.MovieDetail.createRoute(mediaId)
                "tv" -> Screen.TvShowDetail.createRoute(mediaId)
                else -> null
            }

            route?.let {
                // Navigate to the detail screen, clearing the backstack up to home if needed
                navController.navigate(it) {
                    popUpTo(Screen.Home.route) { inclusive = false }
                }
            }

            // Clear the intent extras to avoid re-triggering navigation on configuration changes
            intent.removeExtra("NOTIFICATION_MEDIA_ID")
            intent.removeExtra("NOTIFICATION_MEDIA_TYPE")
        }
    }

    companion object {
        private const val EXTRA_START_DESTINATION =
            "com.kiduyuk.klausk.kiduyutv.extra.START_DESTINATION"
        private const val EXTRA_FINISH_ON_ROOT_BACK =
            "com.kiduyuk.klausk.kiduyutv.extra.FINISH_ON_ROOT_BACK"

        /** Opens the appropriate Compose settings screen for the current device type. */
        fun createSettingsIntent(context: Context): android.content.Intent =
            android.content.Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_START_DESTINATION, Screen.Settings.route)
                putExtra(EXTRA_FINISH_ON_ROOT_BACK, true)
            }
    }

    private fun showExitConfirmationDialog() {
        QuitDialog(
            context = this,
            title = getString(R.string.main_activity_quit_kiduyu_tv),
            message = getString(R.string.main_activity_are_you_sure_you_want_to_exit_the_app),
            positiveButtonText = getString(R.string.main_activity_yes),
            negativeButtonText = getString(R.string.main_activity_no),
            lottieAnimRes = com.kiduyuk.klausk.kiduyutv.R.raw.exit,
            onNo = { /* dismiss — dialog closes itself */ },
            onYes = { finish() }
        ).show()
    }

    private fun checkAndRequestStoragePermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_VIDEO)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_AUDIO)
            }
        } else {
            // Android 12 and below
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            showPermissionExplanationDialog(permissionsToRequest.toTypedArray())
        }
    }

    private fun showPermissionExplanationDialog(permissions: Array<String>) {
        QuitDialog(
            context = this,
            title = getString(R.string.main_activity_storage_permission_required),
            message = getString(R.string.main_activity_kiduyutv_needs_storage_access_to_cache),
            positiveButtonText = getString(R.string.main_activity_grant),
            negativeButtonText = getString(R.string.main_activity_exit_app),
            lottieAnimRes = com.kiduyuk.klausk.kiduyutv.R.raw.exit,
            onNo = { finish() },
            onYes = { requestPermissionLauncher.launch(permissions) }
        ).show()
    }

    private fun showPermissionDeniedDialog() {
        QuitDialog(
            context = this,
            title = getString(R.string.main_activity_permissions_denied),
            message = getString(R.string.main_activity_storage_permissions_are_essential_for),
            positiveButtonText = getString(R.string.main_activity_try_again),
            negativeButtonText = getString(R.string.main_activity_exit_app),
            lottieAnimRes = com.kiduyuk.klausk.kiduyutv.R.raw.exit,
            onNo = { finish() },
            onYes = { checkAndRequestStoragePermissions() }
        ).show()
    }
}
