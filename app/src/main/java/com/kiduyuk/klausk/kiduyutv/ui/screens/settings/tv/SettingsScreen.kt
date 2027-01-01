package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.tv

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistRemove
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.StreamProviderManager
import com.kiduyuk.klausk.kiduyutv.ui.components.ReleaseDetailsDialog
import com.kiduyuk.klausk.kiduyutv.ui.components.UpdateChannelDialog
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamCatalog
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamProviderChoice
import com.kiduyuk.klausk.kiduyutv.ui.screens.trakt.TraktAuthActivity
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.DarkRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.KiduyuTvTheme
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.SurfaceDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextTertiary
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AppLanguage
import com.kiduyuk.klausk.kiduyutv.util.AppLocale
import com.kiduyuk.klausk.kiduyutv.util.AuthManager
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import com.kiduyuk.klausk.kiduyutv.util.QuitDialog
import com.kiduyuk.klausk.kiduyutv.util.RewardedFallbackDispatcher
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private fun String.displayDirectStreamCategory(): String = when (lowercase()) {
    "movies" -> "Movies"
    "tv" -> "TV"
    "moviestv" -> "Movies & TV"
    "anime" -> "Anime"
    else -> this
}

// ─────────────────────────────────────────────────────────────────────────────
// Root Screen
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Settings screen composable that displays app settings, information, and version details.
 * Features a left sidebar navigation with three sections and a main content area.
 *
 * @param onBackClick Callback when the back button is clicked.
 * @param onNavigateToTraktProfile Callback to navigate to Trakt profile screen.
 * @param onNavigateToLicenses Callback to navigate to the licences and attribution screen.
 */
@Composable
fun SettingsScreen( 
    onBackClick: () -> Unit,
    onNavigateToTraktProfile: () -> Unit = {},
    onNavigateToLicenses: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(),
    logcatViewModel: LogcatViewModel = viewModel()
) {
    // Set initial section to ACCOUNT for focus management
    var selectedSection by remember { mutableStateOf(SettingsSection.ACCOUNT) }
    val context = LocalContext.current
    val settingsManager = SettingsManager(context)
    val uiState by viewModel.uiState.collectAsState()
    val liveTvViewModel: LiveTvViewModel = viewModel()

    // Focus management for TV
    val accountNavFocusRequester = remember { FocusRequester() }

    // Request focus on Account section when screen loads
    LaunchedEffect(Unit) {
        accountNavFocusRequester.requestFocus()
    }

    // Auth state from AuthManager - These StateFlows are automatically updated when
    // AuthManager.init() restores persisted login in KiduyuTvApp.onCreate()
    // The UI will recompose automatically when these values change
    val isSignedIn by AuthManager.isSignedIn.collectAsState()
    val userDisplayName by AuthManager.userDisplayName.collectAsState()
    val userEmail by AuthManager.userEmail.collectAsState()
    val userPhotoUrl by AuthManager.userPhotoUrl.collectAsState()
    val isAuthLoading by AuthManager.isLoading.collectAsState()

    // Force recomposition when screen becomes visible to ensure account state is current
    // This handles the case where persisted login was restored before navigating to Settings
    LaunchedEffect(Unit) {
        // AuthManager.init() is already called in KiduyuTvApp.onCreate()
        // which restores persisted login and updates StateFlows
        // StateFlows will trigger recomposition automatically when values change
    }

    var showPhoneLoginDialog by remember { mutableStateOf(false) }
    var showReleaseDetails by remember { mutableStateOf(false) }
    var showUpdateChannelDialog by remember { mutableStateOf(false) }

    if (showReleaseDetails) {
        ReleaseDetailsDialog(
            metadata = uiState.releaseMetadata,
            installedVersion = BuildConfig.VERSION_NAME,
            isLoading = uiState.isReleaseLoading,
            isTv = true,
            onDismiss = { showReleaseDetails = false },
            onRetry = { viewModel.refreshWhatsNew() },
            onOpenCommit = { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
            }
        )
    }

    if (showUpdateChannelDialog) {
        UpdateChannelDialog(
            selectedChannel = uiState.updateChannel,
            isTv = true,
            onChannelSelected = { channel ->
                viewModel.setUpdateChannel(context, channel)
                showUpdateChannelDialog = false
            },
            onDismiss = { showUpdateChannelDialog = false }
        )
    }

    if (showPhoneLoginDialog) {
        PhoneLoginCodeDialog(
            onDismiss = { showPhoneLoginDialog = false },
            onLoginSuccess = { _, _, _, _ ->
                showPhoneLoginDialog = false
            }
        )
    }

    // Load settings data when the screen is first shown
    LaunchedEffect(Unit) {
        viewModel.loadSettingsData(context)
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        // Left sidebar with navigation options
        SettingsSidebar(
            selectedSection = selectedSection,
            onSectionSelect = { selectedSection = it },
            onBackClick = onBackClick,
            accountNavFocusRequester = accountNavFocusRequester,
            modifier = Modifier.width(280.dp)
        )

        // Main content area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(24.dp))
                .background(SurfaceDark)
                .padding(32.dp)
        ) {
            when (selectedSection) {
                SettingsSection.ACCOUNT -> {
                    AccountContent(
                        isSignedIn = isSignedIn,
                        displayName = userDisplayName ?: "User",
                        email = userEmail ?: "",
                        photoUrl = userPhotoUrl,
                        isLoading = isAuthLoading,
                        onSignInClick = { showPhoneLoginDialog = true },
                        onSignOutClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.mobilesettings_screen_sign_out),
                                message = context.getString(R.string.mobilesettings_screen_are_you_sure_you_want_to_sign_out_of_your),
                                positiveButtonText = context.getString(R.string.mobilesettings_screen_sign_out_2),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onNo = {},
                                onYes = {
                                    AuthManager.signOut {
                                        // Handle sign out - UI will auto-update via StateFlow
                                    }
                                }
                            ).show()
                        },
                        onDeleteAccountClick = {
                            // Handle delete account
                        }
                    )
                }

                SettingsSection.APP_SETTINGS -> {
                    AppSettingsContent(
                        context = context,
                        isSignedIn = isSignedIn,
                        // Cache
                        isClearingCache = uiState.isClearingCache,
                        cacheClearSuccess = uiState.cacheClearSuccess,
                        cacheSize = uiState.cacheSize,
                        onClearCacheClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.mobilesettings_screen_clear_cache_2),
                                message = context.getString(R.string.mobilesettings_screen_are_you_sure_you_want_to_clear_the_app),
                                positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onYes = { viewModel.clearCache(context) }
                            ).show()
                        },
                        // My List
                        isClearingMyList = uiState.isClearingMyList,
                        myListClearSuccess = uiState.myListClearSuccess,
                        onClearMyListClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.mobilesettings_screen_clear_my_list_2),
                                message = context.getString(R.string.mobilesettings_screen_are_you_sure_you_want_to_remove_all_items),
                                positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onYes = { viewModel.clearMyList() }
                            ).show()
                        },
                        // Companies
                        isClearingCompanies = uiState.isClearingCompanies,
                        companiesClearSuccess = uiState.companiesClearSuccess,
                        onClearCompaniesClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.settings_screen_clear_companies),
                                message = context.getString(R.string.settings_screen_are_you_sure_you_want_to_remove_all_saved),
                                positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onYes = { viewModel.clearCompanies() }
                            ).show()
                        },
                        // Networks
                        isClearingNetworks = uiState.isClearingNetworks,
                        networksClearSuccess = uiState.networksClearSuccess,
                        onClearNetworksClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.settings_screen_clear_networks),
                                message = context.getString(R.string.settings_screen_are_you_sure_you_want_to_remove_all_saved_2),
                                positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onYes = { viewModel.clearNetworks() }
                            ).show()
                        },
                        // Casts
                        isClearingCasts = uiState.isClearingCasts,
                        castsClearSuccess = uiState.castsClearSuccess,
                        onClearCastsClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.settings_screen_clear_cast),
                                message = context.getString(R.string.settings_screen_are_you_sure_you_want_to_remove_all_saved_3),
                                positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onYes = { viewModel.clearCasts() }
                            ).show()
                        },
                        // Watch History
                        isClearingWatchHistory = uiState.isClearingWatchHistory,
                        watchHistoryClearSuccess = uiState.watchHistoryClearSuccess,
                        onClearWatchHistoryClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.mobilesettings_screen_clear_history),
                                message = context.getString(R.string.mobilesettings_screen_are_you_sure_you_want_to_clear_your_entire),
                                positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onYes = { viewModel.clearWatchHistory() }
                            ).show()
                        },
                        // Live TV
                        playlistUrl = uiState.playlistUrl,
                        isUpdatingLiveTv = uiState.isUpdatingLiveTv,
                        liveTvUpdateSuccess = uiState.liveTvUpdateSuccess,
                        liveTvUpdateError = uiState.liveTvUpdateError,
                        isClearingLiveTvCache = uiState.isClearingLiveTvCache,
                        liveTvClearSuccess = uiState.liveTvClearSuccess,
                        onPlaylistUrlChange = { viewModel.updatePlaylistUrl(it) },
                        onUpdateLiveTvClick = { viewModel.updateLiveTvData(context) },
                        onClearLiveTvCacheClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.settings_screen_clear_live_tv_cache),
                                message = context.getString(R.string.settings_screen_are_you_sure_you_want_to_clear_the_saved),
                                positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onYes = { viewModel.clearLiveTvCache(context) }
                            ).show()
                        },
                        // Scrape Channels
                        isScrapingChannels = uiState.isScrapingChannels,
                        scrapeChannelsSuccess = uiState.scrapeChannelsSuccess,
                        scrapeChannelsError = uiState.scrapeChannelsError,
                        scrapedChannelsCount = uiState.scrapedChannelsCount,
                        onScrapeChannelsClick = { viewModel.scrapeChannels(context) },
                        onRefreshScrapedChannelsClick = { viewModel.refreshScrapedChannels(context) },
                        // Firebase Sync
                        isFirebaseSyncing = uiState.isFirebaseSyncing,
                        firebaseSyncProgress = uiState.firebaseSyncProgress,
                        firebaseSyncMessage = uiState.firebaseSyncMessage,
                        firebaseSyncSuccess = uiState.firebaseSyncSuccess,
                        firebaseSyncError = uiState.firebaseSyncError,
                        firebaseItemsSynced = uiState.firebaseItemsSynced,
                        onSyncWithFirebaseClick = { viewModel.syncDataWithFirebase(context) },
                        // Local Favorites
                        onClearLocalFavoritesClick = {
                            QuitDialog(
                                context = context,
                                title = context.getString(R.string.mobilesettings_screen_clear_local_favorites_2),
                                message = context.getString(R.string.mobilesettings_screen_remove_all_favorite_channels_from_this),
                                positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                                negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                lottieAnimRes = R.raw.exit,
                                onYes = { liveTvViewModel.clearAllLocalFavorites() }
                            ).show()
                        },
                        onSupportKiduyuTvClick = {
                            (context as? Activity)?.let { activity ->
                                RewardedFallbackDispatcher.show(
                                    activity = activity,
                                    onRewarded = {
                                        Toast.makeText(
                                            context,
                                            "Thank you for your support!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onDismissed = {}
                                )
                            }
                        }
                    )
                }

                SettingsSection.SUPPORT -> {
                    SupportContent(
                        onContactSupportClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, SUPPORT_URL.toUri())
                                )
                            }
                        }
                    )
                }

                SettingsSection.LANGUAGE -> {
                    LanguageContent(
                        selectedLanguage = AppLanguage.fromTag(settingsManager.getAppLanguage()),
                        onLanguageSelected = { language ->
                            (context as? Activity)?.let { AppLocale.apply(it, language) }
                        }
                    )
                }

                SettingsSection.TRAKT -> {
                    TraktContent(
                        context = context,
                        onSignInClick = {
                            val intent = Intent(context, TraktAuthActivity::class.java)
                            context.startActivity(intent)
                        },
                        onSignOutClick = {
                            com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager.getInstance(context).signOut()
                        },
                        onViewProfileClick = onNavigateToTraktProfile
                    )
                }

                SettingsSection.PLAYBACK -> {
                    PlaybackContent(
                        defaultProvider = uiState.defaultProvider,
                        defaultDirectStreamProvider = uiState.defaultDirectStreamProvider,
                        directStreamEndpoint = uiState.directStreamEndpoint,
                        onProviderSelect = { viewModel.setDefaultProvider(context, it) },
                        onDirectStreamProviderSelect = {
                            viewModel.setDefaultDirectStreamProvider(context, it)
                        },
                        onDirectStreamEndpointSelect = {
                            viewModel.setDirectStreamEndpoint(context, it)
                        }
                    )
                }

                SettingsSection.LIVE_TV -> {
                    LiveTvSettingsContent()
                }

                SettingsSection.APP_INFORMATION -> {
                    AppInformationContent(
                        appName = "KiduyuTV",
                        appDescription = "KiduyuTV is a streaming application that allows you to watch movies and TV shows. " +
                                "The app features a modern, user-friendly interface with support for a wide range of content. " +
                                "Enjoy seamless navigation, high-quality streaming, and a vast library of entertainment.",
                        websiteUrl = "https://sflatransport.com/api/",
                        onWebsiteClick = {
                            val intent = Intent(Intent.ACTION_VIEW, "https://sflatransport.com/api/".toUri())
                            context.startActivity(intent)
                        }
                    )
                }

                SettingsSection.APP_VERSION -> {
                    AppVersionContent(
                        currentVersion = BuildConfig.VERSION_NAME,
                        releaseTitle = uiState.releaseTitle,
                        releaseNotes = uiState.releaseNotes,
                        isReleaseLoading = uiState.isReleaseLoading,
                        // Update check states
                        isCheckingForUpdates = uiState.isCheckingForUpdates,
                        updateCheckResult = uiState.updateCheckResult,
                        updateAvailable = uiState.updateAvailable,
                        isDownloadingUpdate = uiState.isDownloadingUpdate,
                        downloadProgress = uiState.downloadProgress,
                        onRefreshWhatsNewClick = { viewModel.refreshWhatsNew() },
                        onShowReleaseDetails = { showReleaseDetails = true },
                        onCheckForUpdatesClick = { viewModel.checkForUpdates(context) },
                        onDownloadUpdateClick = { viewModel.downloadAndInstallUpdate(context) },
                        updateChannel = uiState.updateChannel,
                        onUpdateChannelClick = { showUpdateChannelDialog = true },
                        onLicensesClick = onNavigateToLicenses
                    )
                }

                SettingsSection.LOGCAT -> {
                    LogcatContent(
                        context = context,
                        logcatViewModel = logcatViewModel
                    )
                }
        }

    }

}
}

// ─────────────────────────────────────────────────────────────────────────────
// Sidebar
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Sidebar component with navigation options for settings sections.
 */
@Composable
private fun SettingsSidebar(
    selectedSection: SettingsSection,
    onSectionSelect: (SettingsSection) -> Unit,
    onBackClick: () -> Unit,
    accountNavFocusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val sidebarScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxHeight()
            .verticalScroll(sidebarScrollState),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header — back button + "Settings" pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(48.dp)
                    .background(color = CardDark, shape = RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.medialist_screen_back),
                    tint = TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box(
                modifier = Modifier
                    .background(
                        color = TextTertiary.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings),
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.settings),
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // Nav items - Account is first and gets initial focus
        SettingsSection.entries.forEachIndexed { index, section ->
            SettingsNavItem(
                title = stringResource(section.titleRes),
                isSelected = selectedSection == section,
                onClick = { onSectionSelect(section) },
                focusRequester = if (index == 0) accountNavFocusRequester else null
            )
        }
    }
}

/**
 * Individual navigation item in the sidebar.
 */
@Composable
private fun SettingsNavItem(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isSelected -> CardDark
                    isFocused -> CardDark.copy(alpha = 0.6f)
                    else -> Color.Transparent
                }
            )
            .then(
                if (isFocused && !isSelected)
                    Modifier.border(2.dp, DarkRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                else
                    Modifier
            )
            .then(
                if (focusRequester != null)
                    Modifier.focusRequester(focusRequester)
                else
                    Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = title,
            color = if (isSelected || isFocused) TextPrimary else TextSecondary,
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// App Settings — scrollable with three action cards
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Scrollable content for the App Settings section.
 * Contains three independently managed action cards:
 *  1. Storage & Cache — clear Coil/OkHttp/Room cache
 *  2. My List         — wipe saved media
 *  3. Watch History   — wipe watch history
 */
@Composable
private fun AppSettingsContent(
    context: Context,
    isSignedIn: Boolean = false,
    // Cache
    isClearingCache: Boolean,
    cacheClearSuccess: Boolean,
    cacheSize: String,
    onClearCacheClick: () -> Unit,
    // My List
    isClearingMyList: Boolean,
    myListClearSuccess: Boolean,
    onClearMyListClick: () -> Unit,
    // Companies
    isClearingCompanies: Boolean,
    companiesClearSuccess: Boolean,
    onClearCompaniesClick: () -> Unit,
    // Networks
    isClearingNetworks: Boolean,
    networksClearSuccess: Boolean,
    onClearNetworksClick: () -> Unit,
    // Casts
    isClearingCasts: Boolean,
    castsClearSuccess: Boolean,
    onClearCastsClick: () -> Unit,
    // Watch History
    isClearingWatchHistory: Boolean,
    watchHistoryClearSuccess: Boolean,
    onClearWatchHistoryClick: () -> Unit,
    // Live TV
    playlistUrl: String,
    isUpdatingLiveTv: Boolean,
    liveTvUpdateSuccess: Boolean,
    liveTvUpdateError: String?,
    isClearingLiveTvCache: Boolean,
    liveTvClearSuccess: Boolean,
    onPlaylistUrlChange: (String) -> Unit,
    onUpdateLiveTvClick: () -> Unit,
    onClearLiveTvCacheClick: () -> Unit,
    // Scrape Channels
    isScrapingChannels: Boolean,
    scrapeChannelsSuccess: Boolean,
    scrapeChannelsError: String?,
    scrapedChannelsCount: Int,
    onScrapeChannelsClick: () -> Unit,
    onRefreshScrapedChannelsClick: () -> Unit,
    // Firebase Sync
    isFirebaseSyncing: Boolean = false,
    firebaseSyncProgress: Int = 0,
    firebaseSyncMessage: String = "",
    firebaseSyncSuccess: Boolean = false,
    firebaseSyncError: String? = null,
    firebaseItemsSynced: Int? = null,
    onSyncWithFirebaseClick: () -> Unit = {},
    // Local Favorites
    onClearLocalFavoritesClick: () -> Unit = {},
    // Support KiduyuTV
    onSupportKiduyuTvClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = context.getString(R.string.mobilesettings_screen_app_settings),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        SettingsSectionLabel(text = context.getString(R.string.mobilesettings_screen_support_kiduyutv))

        SettingsActionCard(
            description = context.getString(R.string.settings_screen_support_kiduyutv_by_watching_a_short_ad),
            buttonLabel = "Watch an Ad",
            isLoading = false,
            loadingLabel = "Loading ad...",
            successMessage = "",
            showSuccess = false,
            icon = Icons.Default.CardGiftcard,
            onClick = onSupportKiduyuTvClick
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (isSignedIn) {
            SettingsSectionLabel(text = context.getString(R.string.mobilesettings_screen_firebase_sync))

            SettingsActionCard(
                description = context.getString(R.string.settings_screen_push_your_local_data_to_firebase_first_then),
                buttonLabel = "Sync With Firebase",
                isLoading = isFirebaseSyncing,
                loadingLabel = if (firebaseSyncMessage.isNotBlank()) firebaseSyncMessage else "Syncing...",
                successMessage = if (firebaseItemsSynced != null) "Synced! ($firebaseItemsSynced items)" else "Sync complete!",
                showSuccess = firebaseSyncSuccess,
                icon = Icons.Default.Refresh,
                onClick = onSyncWithFirebaseClick
            )

            if (!firebaseSyncError.isNullOrBlank()) {
                Text(
                    text = firebaseSyncError,
                    color = Color(0xFFFF6B6B),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            if (isFirebaseSyncing) {
                LinearProgressIndicator(
                    progress = { (firebaseSyncProgress.coerceIn(0, 6) / 6f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    color = PrimaryRed,
                    trackColor = CardDark
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }

        // ── 1. Storage & Cache ────────────────────────────────────────
        SettingsSectionLabel(text = context.getString(R.string.settings_screen_storage_cache))

        SettingsActionCard(
            description = context.getString(R.string.settings_screen_clear_temporary_files_and_database_cache_to) +
                    "Your My List and Watch History will not be affected.",
            buttonLabel = "Clear Cache ($cacheSize)",
            isLoading = isClearingCache,
            loadingLabel = "Clearing...",
            successMessage = "Cache cleared successfully!",
            showSuccess = cacheClearSuccess,
            icon = Icons.Default.Delete,
            onClick = onClearCacheClick
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ── 2. My List ────────────────────────────────────────────────
        SettingsSectionLabel(text = context.getString(R.string.my_list))

        SettingsActionCard(
            description = context.getString(R.string.settings_screen_remove_all_titles_you_have_saved_to_my_list) +
                    "This action cannot be undone.",
            buttonLabel = "Clear My List",
            isLoading = isClearingMyList,
            loadingLabel = "Clearing...",
            successMessage = "My List cleared!",
            showSuccess = myListClearSuccess,
            icon = Icons.Default.PlaylistRemove,
            onClick = onClearMyListClick
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ── 2a. Companies ─────────────────────────────────────────────
        SettingsSectionLabel(text = context.getString(R.string.settings_screen_companies))

        SettingsActionCard(
            description = context.getString(R.string.settings_screen_remove_all_production_companies_you_have),
            buttonLabel = "Clear Saved Companies",
            isLoading = isClearingCompanies,
            loadingLabel = "Clearing...",
            successMessage = "Companies cleared!",
            showSuccess = companiesClearSuccess,
            icon = Icons.Default.PlaylistRemove,
            onClick = onClearCompaniesClick
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ── 2b. Networks ──────────────────────────────────────────────
        SettingsSectionLabel(text = context.getString(R.string.mobiletvshowdetail_screen_networks))

        SettingsActionCard(
            description = context.getString(R.string.settings_screen_remove_all_tv_networks_you_have_saved_to_my),
            buttonLabel = "Clear Saved Networks",
            isLoading = isClearingNetworks,
            loadingLabel = "Clearing...",
            successMessage = "Networks cleared!",
            showSuccess = networksClearSuccess,
            icon = Icons.Default.PlaylistRemove,
            onClick = onClearNetworksClick
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ── 2c. Casts ─────────────────────────────────────────────────
        SettingsSectionLabel(text = context.getString(R.string.settings_screen_casts))

        SettingsActionCard(
            description = context.getString(R.string.settings_screen_remove_all_cast_members_you_have_saved_to),
            buttonLabel = "Clear Saved Casts",
            isLoading = isClearingCasts,
            loadingLabel = "Clearing...",
            successMessage = "Casts cleared!",
            showSuccess = castsClearSuccess,
            icon = Icons.Default.PlaylistRemove,
            onClick = onClearCastsClick
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ── 3. Watch History ──────────────────────────────────────────
        SettingsSectionLabel(text = context.getString(R.string.settings_screen_watch_history))

        SettingsActionCard(
            description = context.getString(R.string.settings_screen_delete_your_entire_watch_history) +
                    "Your My List will not be affected.",
            buttonLabel = "Delete Watch History",
            isLoading = isClearingWatchHistory,
            loadingLabel = "Deleting...",
            successMessage = "Watch History deleted!",
            showSuccess = watchHistoryClearSuccess,
            icon = Icons.Default.History,
            onClick = onClearWatchHistoryClick
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ── 3a. My Channels (Local Favorites) ──────────────────────────
        SettingsSectionLabel(text = context.getString(R.string.mobilesettings_screen_my_channels))

        SettingsActionCard(
            description = context.getString(R.string.settings_screen_remove_all_favorite_channels_from_this) +
                    "Cloud-saved favorites will not be affected.",
            buttonLabel = "Clear Local Favorites",
            isLoading = false,
            loadingLabel = "Clearing...",
            successMessage = "Local favorites cleared!",
            showSuccess = false,
            icon = Icons.Default.PlaylistRemove,
            onClick = onClearLocalFavoritesClick
        )

        // ── 4. Privacy & Diagnostics ──────────────────────────────────
        // UMP requires a way to reopen the privacy options form when the
        // current region needs it, so this stays reachable now that the
        // dedicated Ads section is gone.
        val activity = context as? Activity
        val privacyOptionsRequired = activity != null &&
                ConsentManager.isPrivacyOptionsRequired(context)
        if (privacyOptionsRequired || BuildConfig.DEBUG) {
            Spacer(modifier = Modifier.height(28.dp))

            SettingsSectionLabel(text = context.getString(R.string.settings_screen_privacy_diagnostics))

            if (privacyOptionsRequired && activity != null) {
                SettingsActionCard(
                    description = context.getString(R.string.settings_screen_review_or_update_your_google_ad_privacy),
                    buttonLabel = "Privacy Options",
                    isLoading = false,
                    loadingLabel = "Opening...",
                    successMessage = "",
                    showSuccess = false,
                    icon = Icons.Default.PrivacyTip,
                    onClick = { ConsentManager.showPrivacyOptionsForm(activity) }
                )

                if (BuildConfig.DEBUG) Spacer(modifier = Modifier.height(20.dp))
            }

            if (BuildConfig.DEBUG) {
                SettingsActionCard(
                    description = context.getString(R.string.settings_screen_open_google_mobile_ads_inspector_to_debug),
                    buttonLabel = "Ad Inspector",
                    isLoading = false,
                    loadingLabel = "Opening...",
                    successMessage = "",
                    showSuccess = false,
                    icon = Icons.Default.Info,
                    onClick = { AdManager.openAdInspector(context) }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// App Information
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Content for the App Information section.
 */
@Composable
private fun AppInformationContent(
    appName: String,
    appDescription: String,
    websiteUrl: String,
    onWebsiteClick: () -> Unit
) {
    val contentScrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(contentScrollState),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.mobilesettings_screen_app_information),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        )

        // App icon placeholder
        // After — replace with this
        Image(
            painter = painterResource(id = R.mipmap.ic_launcher11),
            contentDescription = stringResource(R.string.settings_app_icon, appName),
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(24.dp))
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = appName,
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = appDescription,
            color = TextSecondary,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Website link button
        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (isFocused) DarkRed.copy(alpha = 0.3f) else CardDark)
                .border(
                    width = if (isFocused) 2.dp else 0.dp,
                    color = if (isFocused) DarkRed else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onWebsiteClick
                )
                .focusable(interactionSource = interactionSource)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = websiteUrl,
                color = if (isFocused) TextPrimary else DarkRed,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Support
// ─────────────────────────────────────────────────────────────────────────────

private const val SUPPORT_URL = "https://t.me/kiduyutv"

/**
 * Content for the Support section: one contact card that opens the KiduyuTV
 * Telegram channel.
 */
@Composable
private fun SupportContent(onContactSupportClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.settings_section_support),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Text(
            text = stringResource(R.string.settings_screen_support_description),
            color = TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (isFocused) PrimaryRed.copy(alpha = 0.18f) else CardDark)
                .border(
                    width = if (isFocused) 2.dp else 0.dp,
                    color = if (isFocused) PrimaryRed else Color.Transparent,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onContactSupportClick
                )
                .focusable(interactionSource = interactionSource)
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Chat,
                    contentDescription = null,
                    tint = if (isFocused) Color.White else PrimaryRed,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_screen_contact_support),
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = SUPPORT_URL,
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// App Version
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Content for the App Version section.
 */
@Composable
private fun AppVersionContent(
    currentVersion: String,
    releaseTitle: String?,
    releaseNotes: AnnotatedString?,
    isReleaseLoading: Boolean,
    isCheckingForUpdates: Boolean,
    updateCheckResult: String?,
    updateAvailable: Boolean,
    isDownloadingUpdate: Boolean,
    downloadProgress: Int,
    onRefreshWhatsNewClick: () -> Unit,
    onShowReleaseDetails: () -> Unit,
    onCheckForUpdatesClick: () -> Unit,
    onDownloadUpdateClick: () -> Unit,
    updateChannel: String = SettingsManager.CHANNEL_STABLE,
    onUpdateChannelClick: () -> Unit = {},
    onLicensesClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.mobilesettings_screen_updates),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        val appVersionCard: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardDark)
                    .padding(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_current_version, currentVersion),
                        color = TextSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal
                    )

                    HorizontalDivider(
                        color = TextTertiary.copy(alpha = 0.2f),
                        thickness = 1.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_screen_what_s_new),
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        TextButton(onClick = onRefreshWhatsNewClick) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = PrimaryRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_screen_refresh),
                                color = PrimaryRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // The whole block opens the full release details, the way the
                    // splash screen announces an update.
                    val detailsInteraction = remember { MutableInteractionSource() }
                    val detailsFocused by detailsInteraction.collectIsFocusedAsState()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (detailsFocused) PrimaryRed.copy(alpha = 0.18f) else Color.Transparent
                            )
                            .border(
                                width = if (detailsFocused) 2.dp else 1.dp,
                                color = if (detailsFocused) {
                                    PrimaryRed
                                } else {
                                    TextTertiary.copy(alpha = 0.25f)
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(
                                interactionSource = detailsInteraction,
                                indication = null,
                                onClick = onShowReleaseDetails
                            )
                            .focusable(interactionSource = detailsInteraction)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = releaseTitle
                                ?: stringResource(R.string.mobilesettings_screen_what_s_new),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )

                        when {
                            releaseNotes != null -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = releaseNotes,
                                    color = TextSecondary,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp
                                )
                            }

                            isReleaseLoading -> Text(
                                text = stringResource(R.string.mobilesettings_screen_loading_release_notes),
                                color = TextSecondary,
                                fontSize = 14.sp
                            )

                            else -> Text(
                                text = stringResource(R.string.release_details_error),
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.release_details_view),
                                color = PrimaryRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = PrimaryRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Check for Updates Section ────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_screen_software_updates),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = stringResource(R.string.settings_screen_check_for_the_latest_updates_to_ensure_you),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Check for Updates Button
                    val interactionSource = remember { MutableInteractionSource() }
                    val isFocused by interactionSource.collectIsFocusedAsState()

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isCheckingForUpdates || isDownloadingUpdate -> PrimaryRed.copy(alpha = 0.5f)
                                    isFocused -> PrimaryRed.copy(alpha = 0.8f)
                                    else -> PrimaryRed
                                }
                            )
                            .border(
                                width = if (isFocused) 2.dp else 0.dp,
                                color = if (isFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                enabled = !isCheckingForUpdates && !isDownloadingUpdate,
                                onClick = onCheckForUpdatesClick
                            )
                            .focusable(interactionSource = interactionSource)
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isCheckingForUpdates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = stringResource(R.string.settings_screen_checking),
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Update,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.mobilesettings_screen_check_for_updates),
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Download Update Button (shown when update is available)
                    if (updateAvailable && !isDownloadingUpdate) {
                        val downloadInteractionSource = remember { MutableInteractionSource() }
                        val downloadFocused by downloadInteractionSource.collectIsFocusedAsState()

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        downloadFocused -> Color(0xFF4CAF50).copy(alpha = 0.8f)
                                        else -> Color(0xFF4CAF50)
                                    }
                                )
                                .border(
                                    width = if (downloadFocused) 2.dp else 0.dp,
                                    color = if (downloadFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(
                                    interactionSource = downloadInteractionSource,
                                    indication = null,
                                    onClick = onDownloadUpdateClick
                                )
                                .focusable(interactionSource = downloadInteractionSource)
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_screen_download_update),
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Update Result Message
                if (updateCheckResult != null) {
                    val resultColor = if (updateAvailable) Color(0xFF4CAF50) else TextSecondary
                    Text(
                        text = updateCheckResult,
                        color = resultColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Download Progress
                if (isDownloadingUpdate) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_downloading_update_progress, downloadProgress),
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        LinearProgressIndicator(
                            progress = { downloadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = PrimaryRed,
                            trackColor = TextTertiary.copy(alpha = 0.3f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Update channel, with the current choice shown so it is visible
        // without opening the picker.
        val channelInteractionSource = remember { MutableInteractionSource() }
        val channelFocused by channelInteractionSource.collectIsFocusedAsState()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (channelFocused) PrimaryRed.copy(alpha = 0.18f) else CardDark)
                .border(
                    width = if (channelFocused) 2.dp else 0.dp,
                    color = if (channelFocused) PrimaryRed else Color.Transparent,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = channelInteractionSource,
                    indication = null,
                    onClick = onUpdateChannelClick
                )
                .focusable(interactionSource = channelInteractionSource)
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = if (channelFocused) Color.White else PrimaryRed,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.update_channel),
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.update_channel_description),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                Text(
                    text = if (updateChannel == SettingsManager.CHANNEL_BETA) {
                        stringResource(R.string.update_channel_beta)
                    } else {
                        stringResource(R.string.update_channel_stable)
                    },
                    color = TextSecondary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Licences and attributions, reachable from the updates section.
        val licensesInteractionSource = remember { MutableInteractionSource() }
        val licensesFocused by licensesInteractionSource.collectIsFocusedAsState()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (licensesFocused) PrimaryRed.copy(alpha = 0.18f) else CardDark)
                .border(
                    width = if (licensesFocused) 2.dp else 0.dp,
                    color = if (licensesFocused) PrimaryRed else Color.Transparent,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = licensesInteractionSource,
                    indication = null,
                    onClick = onLicensesClick
                )
                .focusable(interactionSource = licensesInteractionSource)
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Gavel,
                    contentDescription = null,
                    tint = if (licensesFocused) Color.White else PrimaryRed,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.licenses_entry_title),
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.licenses_entry_subtitle),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = stringResource(R.string.settings_screen_app_version),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        appVersionCard()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Playback — default provider selector
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Content for the Playback section.
 * Shows a D-pad-navigable list of provider options; the active selection is
 * highlighted with a red border and a checkmark icon.
 */
@Composable
private fun PlaybackContent(
    defaultProvider: String,
    defaultDirectStreamProvider: String,
    directStreamEndpoint: String,
    onProviderSelect: (String) -> Unit,
    onDirectStreamProviderSelect: (String) -> Unit,
    onDirectStreamEndpointSelect: (String) -> Unit
) {
    val context = LocalContext.current
    var directProviderOptions by remember { mutableStateOf<List<StreamProviderChoice>>(emptyList()) }
    var directProviderLoadError by remember { mutableStateOf<String?>(null) }
    var endpointOptions by remember {
        mutableStateOf(SettingsManager.getCachedDirectStreamEndpointOptions(context))
    }
    var endpointLoading by remember { mutableStateOf(endpointOptions.isEmpty()) }

    LaunchedEffect(Unit) {
        runCatching {
            withContext(Dispatchers.IO) { StreamCatalog.enabled() }
        }.onSuccess { providers ->
            directProviderOptions = providers
            directProviderLoadError = null
        }.onFailure { error ->
            directProviderLoadError = error.message ?: "Unable to load direct-stream providers"
        }
    }
    LaunchedEffect(Unit) {
        endpointLoading = true
        endpointOptions = SettingsManager.fetchDirectStreamEndpointOptions(context)
        val selectedEndpoint = SettingsManager(context).getDirectStreamEndpoint()
        if (selectedEndpoint != directStreamEndpoint) {
            onDirectStreamEndpointSelect(selectedEndpoint)
        }
        endpointLoading = false
    }
    val settingsManager = remember(context) { SettingsManager(context) }
    var directStreamEnabled by remember {
        mutableStateOf(settingsManager.isDirectStreamEnabled())
    }
    var webSnifferEnabled by remember {
        mutableStateOf(settingsManager.isWebSnifferEnabled())
    }
    var autoSkipEnabled by remember {
        mutableStateOf(settingsManager.isAutoSkipSegmentsEnabled())
    }
    val options = listOf(SettingsManager.AUTO) + StreamProviderManager.getProviderNamesForDevice(isTvDevice = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.mobilesettings_screen_playback),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        SettingsSectionLabel(text = stringResource(R.string.mobilesettings_screen_direct_stream))

        val directInteraction = remember { MutableInteractionSource() }
        val directFocused by directInteraction.collectIsFocusedAsState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .border(
                    if (directFocused) 2.dp else 0.dp,
                    if (directFocused) PrimaryRed else Color.Transparent,
                    RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = directInteraction,
                    indication = null
                ) {
                    directStreamEnabled = !directStreamEnabled
                    settingsManager.setDirectStreamEnabled(directStreamEnabled)
                }
                .focusable(interactionSource = directInteraction)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_screen_use_native_direct_stream_player), color = TextPrimary, fontSize = 16.sp)
                Text(
                    "Fetch streams from all enabled providers and skip server selection.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
            Switch(
                checked = directStreamEnabled,
                onCheckedChange = {
                    directStreamEnabled = it
                    settingsManager.setDirectStreamEnabled(it)
                },
                colors = SwitchDefaults.colors(checkedTrackColor = PrimaryRed)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        SettingsSectionLabel(text = stringResource(R.string.mobilesettings_screen_try_web_sniffer))

        val snifferInteraction = remember { MutableInteractionSource() }
        val snifferFocused by snifferInteraction.collectIsFocusedAsState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .border(
                    if (snifferFocused) 2.dp else 0.dp,
                    if (snifferFocused) PrimaryRed else Color.Transparent,
                    RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = snifferInteraction,
                    indication = null
                ) {
                    webSnifferEnabled = !webSnifferEnabled
                    settingsManager.setWebSnifferEnabled(webSnifferEnabled)
                }
                .focusable(interactionSource = snifferInteraction)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mobilesettings_screen_try_web_sniffer), color = TextPrimary, fontSize = 16.sp)
                Text(
                    "Capture the WebView media request and continue in the native player.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
            Switch(
                checked = webSnifferEnabled,
                onCheckedChange = {
                    webSnifferEnabled = it
                    settingsManager.setWebSnifferEnabled(it)
                },
                colors = SwitchDefaults.colors(checkedTrackColor = PrimaryRed)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        SettingsSectionLabel(text = stringResource(R.string.mobilesettings_screen_auto_skip_segments))

        val autoSkipInteraction = remember { MutableInteractionSource() }
        val autoSkipFocused by autoSkipInteraction.collectIsFocusedAsState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .border(
                    if (autoSkipFocused) 2.dp else 0.dp,
                    if (autoSkipFocused) PrimaryRed else Color.Transparent,
                    RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = autoSkipInteraction,
                    indication = null
                ) {
                    autoSkipEnabled = !autoSkipEnabled
                    settingsManager.setAutoSkipSegmentsEnabled(autoSkipEnabled)
                }
                .focusable(interactionSource = autoSkipInteraction)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.mobilesettings_screen_auto_skip_segments),
                    color = TextPrimary,
                    fontSize = 16.sp
                )
                Text(
                    text = if (autoSkipEnabled) {
                        "Automatically skip marked segments during playback"
                    } else {
                        "Require manual skip via the Skip button"
                    },
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
            Switch(
                checked = autoSkipEnabled,
                onCheckedChange = {
                    autoSkipEnabled = it
                    settingsManager.setAutoSkipSegmentsEnabled(it)
                },
                colors = SwitchDefaults.colors(checkedTrackColor = PrimaryRed)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        SettingsSectionLabel(text = stringResource(R.string.mobilesettings_screen_endpoint_url))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_screen_choose_the_backend_used_to_load_provider),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                if (endpointLoading) {
                    Text(
                        text = stringResource(R.string.settings_screen_loading_endpoint_options),
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                } else if (endpointOptions.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_screen_endpoint_options_are_unavailable_check_your),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                } else {
                    endpointOptions.chunked(2).forEach { rowEndpoints ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowEndpoints.forEach { option ->
                                ProviderOptionItem(
                                    option = option.name,
                                    subtitle = option.url,
                                    isSelected = option.url == directStreamEndpoint,
                                    onClick = { onDirectStreamEndpointSelect(option.url) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowEndpoints.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionLabel(text = stringResource(R.string.mobilesettings_screen_default_direct_stream_provider))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_screen_provider_categories_are_loaded_from_the) +
                            "or Movies & TV providers. TV series use TV or Movies & TV providers. " +
                            "Anime titles use Anime providers only. A default is used only when " +
                            "it matches the title category. All Providers will be removed in a " +
                            "future update, so choose one provider.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                directProviderLoadError?.let { error ->
                    Text(
                        text = stringResource(R.string.settings_provider_list_unavailable, error),
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                val directOptions = directProviderOptions.ifEmpty { listOf(StreamCatalog.default) }
                directOptions.chunked(2).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowOptions.forEach { option ->
                            ProviderOptionItem(
                                option = if (option.categories.isNotEmpty()) {
                                    "${option.displayName} · " + option.categories.joinToString(" · ") {
                                        it.displayDirectStreamCategory()
                                    }
                                } else {
                                    option.displayName
                                },
                                isSelected = option.key.ifBlank { SettingsManager.AUTO } ==
                                    defaultDirectStreamProvider,
                                onClick = {
                                    onDirectStreamProviderSelect(
                                        option.key.ifBlank { SettingsManager.AUTO }
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowOptions.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionLabel(text = stringResource(R.string.mobilesettings_screen_default_provider))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_screen_choose_which_provider_opens_automatically) +
                            "Set to \"Auto\" to always see the full provider list.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Display providers in 2 columns for TV
                val rows = options.chunked(2)
                rows.forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowOptions.forEach { option ->
                            ProviderOptionItem(
                                option = option,
                                isSelected = option == defaultProvider,
                                onClick = { onProviderSelect(option) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        // Add empty spacer if odd number of items
                        if (rowOptions.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderOptionItem(
    option: String,
    subtitle: String? = null,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isSelected -> PrimaryRed.copy(alpha = 0.12f)
                    isFocused -> SurfaceDark
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (isSelected || isFocused) 2.dp else 1.dp,
                color = when {
                    isSelected -> PrimaryRed
                    isFocused -> DarkRed.copy(alpha = 0.6f)
                    else -> TextTertiary.copy(alpha = 0.2f)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
            contentDescription = null,
            tint = if (isSelected) PrimaryRed else TextSecondary,
            modifier = Modifier.size(24.dp)
        )

        
        Text(
            text = option,
            color = if (isSelected || isFocused) TextPrimary else TextSecondary,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center
        )
        subtitle?.let { endpointUrl ->
            Text(
                text = endpointUrl,
                color = TextTertiary,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                textAlign = TextAlign.Center,
                softWrap = true
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared UI components
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Section heading label used inside AppSettingsContent.
 */
@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = TextPrimary,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

/**
 * Reusable card that shows a description, an action button with loading/success states,
 * and an optional success confirmation message.
 *
 * @param description   Helper text shown above the button.
 * @param buttonLabel   Label shown on the button when idle.
 * @param isLoading     When true, shows a spinner and disables the button.
 * @param loadingLabel  Label shown on the button while loading.
 * @param successMessage Text shown after a successful action.
 * @param showSuccess   Whether to display the success message.
 * @param icon          Icon shown to the left of the button label when idle.
 * @param onClick       Triggered when the button is pressed.
 */
@Composable
private fun SettingsActionCard(
    description: String,
    buttonLabel: String,
    isLoading: Boolean,
    loadingLabel: String,
    successMessage: String,
    showSuccess: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .padding(24.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {


            Text(
                text = description,
                color = TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Action button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isLoading -> PrimaryRed.copy(alpha = 0.5f)
                                isFocused -> PrimaryRed.copy(alpha = 0.8f)
                                else -> PrimaryRed
                            }
                        )
                        .border(
                            width = if (isFocused) 2.dp else 0.dp,
                            color = if (isFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            enabled = !isLoading,
                            onClick = onClick
                        )
                        .focusable(interactionSource = interactionSource)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isLoading) loadingLabel else buttonLabel,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Success feedback
                if (showSuccess) {
                    Text(
                        text = successMessage,
                        color = Color(0xFF4CAF50),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Card component for Live TV settings with URL inputs and action buttons.
 * Includes Scrape Channels button for dlhd.pk integration.
 */
@Composable
private fun LiveTvSettingsCard(
    playlistUrl: String,
    isUpdatingLiveTv: Boolean,
    updateSuccess: Boolean,
    updateError: String?,
    isClearingCache: Boolean,
    clearSuccess: Boolean,
    onPlaylistUrlChange: (String) -> Unit,
    onUpdateClick: () -> Unit,
    onClearCacheClick: () -> Unit,
    // Scrape Channels
    isScrapingChannels: Boolean,
    scrapeChannelsSuccess: Boolean,
    scrapeChannelsError: String?,
    scrapedChannelsCount: Int,
    onScrapeChannelsClick: () -> Unit,
    onRefreshScrapedChannelsClick: () -> Unit
) {
    var playlistText by remember { mutableStateOf(playlistUrl) }

    // Update local state when prop changes
    LaunchedEffect(playlistUrl) {
        playlistText = playlistUrl
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Description
        Text(
            text = stringResource(R.string.settings_screen_configure_your_live_tv_playlist_by),
            color = TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )

        // Playlist URL input
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.settings_screen_playlist_url_m3u),
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            UrlInputField(
                value = playlistText,
                onValueChange = {
                    playlistText = it
                    onPlaylistUrlChange(it)
                },
                placeholder = "https://example.com/playlist.m3u"
            )
        }

        // Buttons row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Update/Save button
            val updateInteractionSource = remember { MutableInteractionSource() }
            val isUpdateFocused by updateInteractionSource.collectIsFocusedAsState()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isUpdatingLiveTv -> PrimaryRed.copy(alpha = 0.5f)
                            isUpdateFocused -> PrimaryRed.copy(alpha = 0.8f)
                            else -> PrimaryRed
                        }
                    )
                    .border(
                        width = if (isUpdateFocused) 2.dp else 0.dp,
                        color = if (isUpdateFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(
                        interactionSource = updateInteractionSource,
                        indication = null,
                        enabled = !isUpdatingLiveTv,
                        onClick = onUpdateClick
                    )
                    .focusable(interactionSource = updateInteractionSource),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isUpdatingLiveTv) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = stringResource(R.string.settings_screen_updating),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Update,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_screen_update_save),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Clear Cache button
            val clearInteractionSource = remember { MutableInteractionSource() }
            val isClearFocused by clearInteractionSource.collectIsFocusedAsState()

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isClearingCache -> TextTertiary.copy(alpha = 0.5f)
                            isClearFocused -> TextTertiary.copy(alpha = 0.8f)
                            else -> TextTertiary.copy(alpha = 0.3f)
                        }
                    )
                    .border(
                        width = if (isClearFocused) 2.dp else 1.dp,
                        color = if (isClearFocused) PrimaryRed else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(
                        interactionSource = clearInteractionSource,
                        indication = null,
                        enabled = !isClearingCache,
                        onClick = onClearCacheClick
                    )
                    .focusable(interactionSource = clearInteractionSource)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isClearingCache) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = TextPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isClearingCache) "Clearing..." else "Clear Cache",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Status messages
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (updateSuccess) {
                Text(
                    text = stringResource(R.string.settings_screen_live_tv_data_updated_successfully),
                    color = Color(0xFF4CAF50),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (clearSuccess) {
                Text(
                    text = stringResource(R.string.settings_screen_cache_cleared),
                    color = Color(0xFF4CAF50),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (!updateError.isNullOrBlank()) {
            Text(
                text = updateError,
                color = Color(0xFFFF6B6B),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // ── Scrape Channels Section ───────────────────────────────────────────
        HorizontalDivider(
            color = TextTertiary.copy(alpha = 0.2f),
            thickness = 1.dp,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Scrape Channels header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.settings_screen_scrape_channels_from_dlstreams_st),
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (scrapedChannelsCount > 0) {
                        "$scrapedChannelsCount channels cached"
                    } else {
                        "Fetch live channels from DaddyLive"
                    },
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Scrape Channels button
        val scrapeInteractionSource = remember { MutableInteractionSource() }
        val isScrapeFocused by scrapeInteractionSource.collectIsFocusedAsState()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        isScrapingChannels -> PrimaryRed.copy(alpha = 0.5f)
                        isScrapeFocused -> PrimaryRed.copy(alpha = 0.8f)
                        else -> PrimaryRed
                    }
                )
                .border(
                    width = if (isScrapeFocused) 2.dp else 0.dp,
                    color = if (isScrapeFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(
                    interactionSource = scrapeInteractionSource,
                    indication = null,
                    enabled = !isScrapingChannels,
                    onClick = onScrapeChannelsClick
                )
                .focusable(interactionSource = scrapeInteractionSource),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isScrapingChannels) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = stringResource(R.string.settings_screen_scraping),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.mobilelivetv_screen_scrape_channels),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Scrape status messages
        if (scrapeChannelsSuccess) {
            Text(
                text = stringResource(R.string.settings_channels_scraped, scrapedChannelsCount),
                color = Color(0xFF4CAF50),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (!scrapeChannelsError.isNullOrBlank()) {
            Text(
                text = scrapeChannelsError,
                color = Color(0xFFFF6B6B),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Info text
        Text(
            text = stringResource(R.string.settings_screen_scraped_channels_are_cached_for_24_hours_go),
            color = TextTertiary,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/**
 * Reusable URL input field with focus support for TV navigation.
 */
@Composable
private fun UrlInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isFocused -> SurfaceDark
                    else -> CardDark.copy(alpha = 0.5f)
                }
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = when {
                    isFocused -> DarkRed.copy(alpha = 0.6f)
                    else -> TextTertiary.copy(alpha = 0.2f)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    keyboardController?.show()
                }
            )
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = TextPrimary,
                fontSize = 14.sp
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri
            ),
            singleLine = true,
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = TextTertiary,
                            fontSize = 14.sp
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Live TV — playlist and channel visibility settings
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Content for the LiveTv section. Country playlist refresh and channel visibility
 * belong here because they affect the Live TV catalogue rather than playback.
 */
@Composable
private fun LiveTvSettingsContent() {
    val context = LocalContext.current
    val liveTvViewModel: LiveTvViewModel = viewModel()
    val liveTvUiState by liveTvViewModel.uiState.collectAsState()
    val settingsManager = remember(context) { SettingsManager(context) }
    var hide18PlusChannels by remember {
        mutableStateOf(settingsManager.isHide18PlusChannelsEnabled())
    }

    LaunchedEffect(Unit) {
        liveTvViewModel.initialize(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.mobilesettings_screen_livetv),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionLabel(text = stringResource(R.string.settings_screen_iptv_country_playlists))

        val playlistRefreshInteraction = remember { MutableInteractionSource() }
        val playlistRefreshFocused by playlistRefreshInteraction.collectIsFocusedAsState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .border(
                    if (playlistRefreshFocused) 2.dp else 0.dp,
                    if (playlistRefreshFocused) PrimaryRed else Color.Transparent,
                    RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = playlistRefreshInteraction,
                    indication = null,
                    enabled = !liveTvUiState.isCountryPlaylistRefreshing
                ) { liveTvViewModel.loadPlaylist(forceRefresh = true) }
                .focusable(interactionSource = playlistRefreshInteraction)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mobilesettings_screen_refresh_iptv_country_playlists), color = TextPrimary, fontSize = 16.sp)
                Text(
                    if (liveTvUiState.isCountryPlaylistRefreshing)
                        "Updating playlists used by Live TV..."
                    else
                        "Download the latest country playlists used by Live TV.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                if (liveTvUiState.isCountryPlaylistRefreshing) {
                    val refreshPercent = ((liveTvUiState.countryPlaylistRefreshProgress ?: 0f) * 100f)
                        .toInt()
                        .coerceIn(0, 100)
                    Text(
                        text = stringResource(R.string.settings_refresh_percent, refreshPercent),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    LinearProgressIndicator(
                        progress = { liveTvUiState.countryPlaylistRefreshProgress ?: 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        color = PrimaryRed,
                        trackColor = SurfaceDark
                    )
                }
            }
            if (liveTvUiState.isCountryPlaylistRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = PrimaryRed,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.Update, contentDescription = stringResource(R.string.settings_screen_refresh_playlists), tint = TextPrimary)
            }
        }


        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionLabel(text = stringResource(R.string.settings_screen_channel_visibility))

        val hide18PlusInteraction = remember { MutableInteractionSource() }
        val hide18PlusFocused by hide18PlusInteraction.collectIsFocusedAsState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .border(
                    if (hide18PlusFocused) 2.dp else 0.dp,
                    if (hide18PlusFocused) PrimaryRed else Color.Transparent,
                    RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = hide18PlusInteraction,
                    indication = null
                ) {
                    hide18PlusChannels = !hide18PlusChannels
                    liveTvViewModel.setHide18PlusChannels(hide18PlusChannels)
                }
                .focusable(interactionSource = hide18PlusInteraction)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mobilesettings_screen_hide_18_channels), color = TextPrimary, fontSize = 16.sp)
                Text(
                    "Hide channels with 18+ in the title from Live TV tabs and search.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
            Switch(
                checked = hide18PlusChannels,
                onCheckedChange = {
                    hide18PlusChannels = it
                    liveTvViewModel.setHide18PlusChannels(it)
                },
                colors = SwitchDefaults.colors(checkedTrackColor = PrimaryRed)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Enum
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Enum representing the top-level settings sections.
 */
private enum class SettingsSection(@StringRes val titleRes: Int) {
    ACCOUNT(R.string.settings_section_account),
    APP_SETTINGS(R.string.settings_section_app_settings),
    SUPPORT(R.string.settings_section_support),
    LANGUAGE(R.string.settings_section_language),
    TRAKT(R.string.settings_section_trakt),
    PLAYBACK(R.string.settings_section_playback),
    LIVE_TV(R.string.settings_section_live_tv),
    APP_INFORMATION(R.string.settings_section_app_information),
    APP_VERSION(R.string.settings_section_app_version),
    LOGCAT(R.string.settings_section_logcat)
}

// ─────────────────────────────────────────────────────────────────────────────
// Account Section
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Content for the Account section.
 */
@Composable
private fun AccountContent(
    isSignedIn: Boolean,
    displayName: String,
    email: String,
    photoUrl: String?,
    isLoading: Boolean,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.mobilesettings_screen_account),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        if (isSignedIn) {
            AccountSignedInCard(
                displayName = displayName,
                email = email,
                photoUrl = photoUrl,
                onSignOutClick = onSignOutClick,
                onDeleteAccountClick = onDeleteAccountClick
            )
        } else {
            AccountSignInCard(
                onSignInClick = onSignInClick,
                isLoading = isLoading
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Logcat Section
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Content for the Logcat section.
 * Allows users to view, export, and clear application logs.
 */
@Composable
private fun LogcatContent(
    context: Context,
    logcatViewModel: LogcatViewModel
) {
    val logContent by logcatViewModel.logContent.collectAsState()
    val logFiles by logcatViewModel.logFiles.collectAsState()
    val isCapturing by logcatViewModel.isCapturing.collectAsState()
    val isLoading by logcatViewModel.isLoading.collectAsState()
    val selectedFile by logcatViewModel.selectedFile.collectAsState()
    val exportIntent by logcatViewModel.exportIntent.collectAsState()
    val message by logcatViewModel.message.collectAsState()

    // Track whether the full-screen log viewer dialog is open
    var showLogcatDialog by remember { mutableStateOf(false) }

    // Logcat Viewer Dialog — shows full log content in a scrollable full-screen dialog
    if (showLogcatDialog) {
        LogcatViewerDialog(
            logContent = logContent,
            onDismiss = { showLogcatDialog = false }
        )
    }

    // Handle export intent
    LaunchedEffect(exportIntent) {
        exportIntent?.let { intent ->
            context.startActivity(intent)
            logcatViewModel.clearExportIntent()
        }
    }

    // Show snackbar/message
    LaunchedEffect(message) {
        message?.let {
            // In a real app, you'd show a Snackbar here
            logcatViewModel.clearMessage()
        }
    }

    // Load initial data
    LaunchedEffect(Unit) {
        logcatViewModel.loadLogContent()
        logcatViewModel.refreshLogFiles()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.settings_screen_logcat_viewer),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Capture Status Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (isCapturing) Color(0xFF4CAF50) else Color(0xFFFF6B6B))
                        )
                        Text(
                            text = if (isCapturing) "Capturing" else "Not Capturing",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Start/Stop Button
                    val interactionSource = remember { MutableInteractionSource() }
                    val isFocused by interactionSource.collectIsFocusedAsState()

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isFocused) if (isCapturing) Color(0xFFFF6B6B).copy(alpha = 0.8f) else Color(0xFF4CAF50).copy(alpha = 0.8f) else if (isCapturing) Color(0xFFFF6B6B) else Color(0xFF4CAF50))
                            .border(
                                width = if (isFocused) 2.dp else 0.dp,
                                color = if (isFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    if (isCapturing) {
                                        logcatViewModel.stopCapture()
                                    } else {
                                        logcatViewModel.startCapture()
                                    }
                                }
                            )
                            .focusable(interactionSource = interactionSource)
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCapturing) "Stop Capture" else "Start Capture",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Text(
                    text = if (isCapturing) stringResource(R.string.settings_logcat_capturing) else stringResource(R.string.settings_logcat_not_capturing),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // View Logcat Button
            ActionButton(
                label = stringResource(R.string.settings_screen_view_logcat),
                icon = Icons.Default.PlayCircle,
                isLoading = isLoading,
                onClick = { showLogcatDialog = true },
                modifier = Modifier.weight(1f)
            )

            // Export Button
            ActionButton(
                label = stringResource(R.string.settings_screen_export),
                icon = Icons.Default.Download,
                isLoading = false,
                onClick = { logcatViewModel.exportLogFile() },
                modifier = Modifier.weight(1f)
            )

            // Clear Button
            ActionButton(
                label = stringResource(R.string.search_screen_clear_all),
                icon = Icons.Default.Delete,
                isLoading = false,
                isDestructive = true,
                onClick = {
                    QuitDialog(
                        context = context,
                        title = context.getString(R.string.settings_screen_clear_all_logs),
                        message = context.getString(R.string.settings_screen_are_you_sure_you_want_to_delete_all_log),
                        positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                        negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                        lottieAnimRes = R.raw.exit,
                        onNo = {},
                        onYes = { logcatViewModel.clearAllLogs() }
                    ).show()
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Log Files List (if multiple files exist)
        if (logFiles.size > 1) {
            SettingsSectionLabel(text = stringResource(R.string.settings_log_files, logFiles.size))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardDark)
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    logFiles.take(5).forEach { file ->
                        val isSelected = file == selectedFile
                        val fileInteractionSource = remember { MutableInteractionSource() }
                        val isFileFocused by fileInteractionSource.collectIsFocusedAsState()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> PrimaryRed.copy(alpha = 0.2f)
                                        isFileFocused -> CardDark
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isFileFocused) 1.dp else 0.dp,
                                    color = if (isFileFocused) PrimaryRed.copy(alpha = 0.5f) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable(
                                    interactionSource = fileInteractionSource,
                                    indication = null,
                                    onClick = { logcatViewModel.loadLogFile(file) }
                                )
                                .focusable(interactionSource = fileInteractionSource)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = file.name,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                                )
                                Text(
                                    text = formatFileSize(file.length()) + " • " + formatTimestamp(file.lastModified()),
                                    color = TextTertiary,
                                    fontSize = 12.sp
                                )
                            }

                            IconButton(
                                onClick = { logcatViewModel.exportLogFile(file) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = stringResource(R.string.settings_screen_export),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (logFiles.size > 5) {
                        Text(
                            text = stringResource(R.string.settings_more_files, logFiles.size - 5),
                            color = TextTertiary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Info Text
        Text(
            text = stringResource(R.string.settings_screen_logs_are_stored_in_the_app_s_private),
            color = TextTertiary,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}

/**
 * Full-screen scrollable dialog for viewing the complete logcat output.
 *
 * Displays the entire log file content as a line-per-item LazyColumn inside a
 * dismissable overlay dialog that takes up the full screen on TV. The list is
 * focusable and handles D-pad Up/Down directly so it scrolls even though the
 * platform's default focus system has no other focusable target inside it;
 * focus escapes back toward the Close button at the top/bottom edges of the list.
 */
@Composable
private fun LogcatViewerDialog(
    logContent: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .padding(32.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Focus requesters — Close button gets initial focus; the log list
                // requests focus once the user reaches it via D-pad Down from Close.
                val closeFocusRequester = remember { FocusRequester() }
                val logFocusRequester = remember { FocusRequester() }
                val listState = rememberLazyListState()
                val coroutineScope = rememberCoroutineScope()

                // Focus management: Request focus on Close button when the dialog is shown
                LaunchedEffect(Unit) {
                    closeFocusRequester.requestFocus()
                }

                // Split into lines once per logContent change so the LazyColumn can
                // lay out/scroll a bounded item count instead of one giant Text blob.
                val logLines = remember(logContent) {
                    if (logContent.isBlank()) emptyList() else logContent.lines()
                }

                // Level filter state — null = show all, "I" = info only, "E" = error only.
                // Mutually exclusive: clicking the active filter clears it (back to all).
                var filterLevel by remember { mutableStateOf<String?>(null) }

                // threadtime format: "MM-DD HH:MM:SS.SSS  PID  TID P TAG: ..."
                // Anchor to the line start and capture the single-letter priority field.
                val threadtimePriority = remember {
                    Regex("""^\S+\s+\S+\s+\d+\s+\d+\s+([VDIWEFS])\b""")
                }

                // Apply the level filter to the parsed lines.
                val displayedLines = remember(logLines, filterLevel) {
                    when (filterLevel) {
                        null -> logLines
                        else -> logLines.filter { line ->
                            threadtimePriority.find(line)?.groupValues?.getOrNull(1) == filterLevel
                        }
                    }
                }

                // When the filter changes, jump back to the top so the user sees the
                // first match instead of wherever the previous scroll position was.
                LaunchedEffect(filterLevel) {
                    if (filterLevel != null) listState.scrollToItem(0)
                }

                // Header row with title, level filter buttons, and close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_screen_logcat_viewer),
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (filterLevel != null) {
                            Text(
                                text = stringResource(R.string.settings_logcat_showing, displayedLines.size, logLines.size, filterLevel.orEmpty()),
                                color = TextTertiary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // --- Log.i filter button ---
                        val isIActive = filterLevel == "I"
                        val infoColor = Color(0xFF2196F3)
                        val iInteractionSource = remember { MutableInteractionSource() }
                        val isIFocused by iInteractionSource.collectIsFocusedAsState()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isIActive) infoColor else CardDark)
                                .border(
                                    width = if (isIFocused) 2.dp else 1.dp,
                                    color = if (isIFocused) Color.White.copy(alpha = 0.5f) else infoColor.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable(
                                    interactionSource = iInteractionSource,
                                    indication = null,
                                    onClick = {
                                        filterLevel = if (isIActive) null else "I"
                                    }
                                )
                                .onKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.key == Key.DirectionDown &&
                                        displayedLines.isNotEmpty()
                                    ) {
                                        logFocusRequester.requestFocus()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .focusable(interactionSource = iInteractionSource)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Log.i",
                                color = if (isIActive) Color.White else infoColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // --- Log.e filter button ---
                        val isEActive = filterLevel == "E"
                        val errorColor = Color(0xFFFF6B6B)
                        val eInteractionSource = remember { MutableInteractionSource() }
                        val isEFocused by eInteractionSource.collectIsFocusedAsState()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isEActive) errorColor else CardDark)
                                .border(
                                    width = if (isEFocused) 2.dp else 1.dp,
                                    color = if (isEFocused) Color.White.copy(alpha = 0.5f) else errorColor.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable(
                                    interactionSource = eInteractionSource,
                                    indication = null,
                                    onClick = {
                                        filterLevel = if (isEActive) null else "E"
                                    }
                                )
                                .onKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.key == Key.DirectionDown &&
                                        displayedLines.isNotEmpty()
                                    ) {
                                        logFocusRequester.requestFocus()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .focusable(interactionSource = eInteractionSource)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Log.e",
                                color = if (isEActive) Color.White else errorColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // --- Close button ---
                        val interactionSource = remember { MutableInteractionSource() }
                        val isFocused by interactionSource.collectIsFocusedAsState()

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isFocused) PrimaryRed.copy(alpha = 0.8f) else PrimaryRed)
                                .border(
                                    width = if (isFocused) 2.dp else 0.dp,
                                    color = if (isFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .focusRequester(closeFocusRequester)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onDismiss
                                )
                                .onKeyEvent { keyEvent ->
                                    // Let Down move focus from Close into the log list.
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.key == Key.DirectionDown &&
                                        displayedLines.isNotEmpty()
                                    ) {
                                        logFocusRequester.requestFocus()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .focusable(interactionSource = interactionSource)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.track_close),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.track_close),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                    }
                }
            }

                // Scrollable log content area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardDark)
                        .padding(20.dp)
                ) {
                    when {
                        logLines.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_screen_no_logs_available_nstart_capture_to_collect),
                                    color = TextTertiary,
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 24.sp
                                )
                            }
                        }
                        displayedLines.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_logcat_no_entries, filterLevel.orEmpty()),
                                    color = TextTertiary,
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 24.sp
                                )
                            }
                        }
                        else -> {
                            val listInteractionSource = remember { MutableInteractionSource() }
                            val isListFocused by listInteractionSource.collectIsFocusedAsState()

                            // Wrap LazyColumn in a focusable Box for reliable TV scrolling
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(
                                        width = if (isListFocused) 2.dp else 0.dp,
                                        color = if (isListFocused) PrimaryRed.copy(alpha = 0.5f) else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .focusRequester(logFocusRequester)
                                    .onKeyEvent { keyEvent ->
                                        if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false

                                        when (keyEvent.key) {
                                            Key.DirectionDown -> {
                                                coroutineScope.launch {
                                                    val next = (listState.firstVisibleItemIndex + 20) //
                                                        .coerceAtMost(displayedLines.lastIndex)
                                                    listState.animateScrollToItem(next)
                                                }
                                                true
                                            }

                                            Key.DirectionUp -> {
                                                if (listState.firstVisibleItemIndex == 0) {
                                                    closeFocusRequester.requestFocus()
                                                    true
                                                } else {
                                                    coroutineScope.launch {
                                                        val prev = (listState.firstVisibleItemIndex - 20)
                                                            .coerceAtLeast(0)
                                                        listState.animateScrollToItem(prev)
                                                    }
                                                    true
                                                }
                                            }

                                            else -> false
                                        }
                                    }
                                    .focusable(interactionSource = listInteractionSource)
                            ) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(displayedLines) { line ->
                                        Text(
                                            text = line,
                                            color = TextSecondary,
                                            fontSize = 13.sp,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable action button for the logcat section.
 */
@Composable
private fun ActionButton(
    label: String,
    icon: ImageVector,
    isLoading: Boolean,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isDestructive && isFocused -> Color.Red.copy(alpha = 0.8f)
                    isDestructive -> Color.Red.copy(alpha = 0.7f)
                    isFocused -> PrimaryRed.copy(alpha = 0.8f)
                    else -> CardDark
                }
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = when {
                    isFocused && isDestructive -> Color.White.copy(alpha = 0.5f)
                    isFocused -> PrimaryRed.copy(alpha = 0.5f)
                    isDestructive -> Color.Red.copy(alpha = 0.3f)
                    else -> TextTertiary.copy(alpha = 0.2f)
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .focusable(interactionSource = interactionSource),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDestructive) Color.White else TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    color = if (isDestructive) Color.White else TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Formats file size to human-readable format.
 */
private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}

/**
 * Formats timestamp to readable format.
 */
private fun formatTimestamp(millis: Long): String {
    val sdf = java.text.SimpleDateFormat("MMM dd, HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(millis))
}

@Composable
private fun AccountSignInCard(
    onSignInClick: () -> Unit,
    isLoading: Boolean
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Column(
        modifier = Modifier
            .width(400.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SurfaceDark),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.mobilesettings_screen_not_signed_in),
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.settings_screen_sign_in_with_your_phone_to_sync_your_data),
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Sign in with Phone button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isFocused) PrimaryRed else SurfaceDark)
                .border(
                    width = if (isFocused) 2.dp else 0.dp,
                    color = if (isFocused) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onSignInClick
                )
                .focusable(interactionSource = interactionSource),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Login,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_screen_login_with_phone),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountSignedInCard(
    displayName: String,
    email: String,
    photoUrl: String?,
    onSignOutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
    val signOutInteractionSource = remember { MutableInteractionSource() }
    val isSignOutFocused by signOutInteractionSource.collectIsFocusedAsState()

    val deleteInteractionSource = remember { MutableInteractionSource() }
    val isDeleteFocused by deleteInteractionSource.collectIsFocusedAsState()

    Column(
        modifier = Modifier
            .width(480.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .padding(28.dp)
    ) {
        // Account status badge
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF4CAF50).copy(alpha = 0.15f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50))
            )
            Text(
                text = stringResource(R.string.settings_screen_connected),
                color = Color(0xFF4CAF50),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile photo with border
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .border(3.dp, PrimaryRed, CircleShape)
                    .background(CardDark),
                contentAlignment = Alignment.Center
            ) {
                if (photoUrl != null) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = stringResource(R.string.mobilesettings_screen_profile_photo),
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(PrimaryRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.firstOrNull()?.uppercase() ?: "U",
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(24.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = email,
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalDivider(
            color = TextTertiary.copy(alpha = 0.15f),
            thickness = 1.dp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Account info section
        Text(
            text = stringResource(R.string.settings_screen_account_info),
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(12.dp))

        AccountInfoRow(
            icon = Icons.Default.Login,
            label = stringResource(R.string.settings_screen_signed_in_via),
            value = "Phone Authorization"
        )

        AccountInfoRow(
            icon = Icons.Default.Refresh,
            label = stringResource(R.string.settings_screen_data_syncing),
            value = "Enabled"
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Sign out button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isSignOutFocused) PrimaryRed else SurfaceDark)
                .border(
                    width = if (isSignOutFocused) 2.dp else 0.dp,
                    color = if (isSignOutFocused) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(
                    interactionSource = signOutInteractionSource,
                    indication = null,
                    onClick = onSignOutClick
                )
                .focusable(interactionSource = signOutInteractionSource),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.mobilesettings_screen_sign_out_2),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Delete account button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDeleteFocused) Color.Red.copy(alpha = 0.1f) else Color.Transparent)
                .border(
                    width = if (isDeleteFocused) 2.dp else 0.dp,
                    color = if (isDeleteFocused) Color.Red else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(
                    interactionSource = deleteInteractionSource,
                    indication = null,
                    onClick = onDeleteAccountClick
                )
                .focusable(interactionSource = deleteInteractionSource),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = Color.Red,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.mobilesettings_screen_delete_account),
                    color = Color.Red,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun AccountInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 14.sp
            )
        }
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Dialog for entering the 6-digit code generated from the phone.
 */
@Composable
private fun PhoneLoginCodeDialog(
    onDismiss: () -> Unit,
    onLoginSuccess: (uid: String, displayName: String?, email: String?, photoUrl: String?) -> Unit
) {
    var generatedCode by remember { mutableStateOf("") }
    var countdown by remember { mutableStateOf(60) }
    var listenerRegistration by remember { mutableStateOf<ListenerRegistration?>(null) }
    var isCompleting by remember { mutableStateOf(false) }
    val cancelInteractionSource = remember { MutableInteractionSource() }
    val isCancelFocused by cancelInteractionSource.collectIsFocusedAsState()
    val cancelFocusRequester = remember { FocusRequester() }

    // Cleanup function to remove Firestore listener and generated code doc.
    fun cleanup() {
        listenerRegistration?.remove()
        listenerRegistration = null
        if (generatedCode.isNotBlank()) {
            FirebaseFirestore.getInstance()
                .collection("tvCodes")
                .document(generatedCode)
                .delete()
        }
    }

    // Countdown timer
    LaunchedEffect(Unit) {
        while (countdown > 0) {
            kotlinx.coroutines.delay(1000)
            countdown--
        }
        if (!isCompleting) {
            cleanup()
            onDismiss()
        }
    }

    // Generate code and start listening for linked custom token.
    LaunchedEffect(Unit) {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            try {
                auth.signInAnonymously().await()
            } catch (_: Exception) {
                cleanup()
                onDismiss()
                return@LaunchedEffect
            }
        }

        val tvUid = auth.currentUser?.uid ?: run {
            cleanup()
            onDismiss()
            return@LaunchedEffect
        }

        // 1. Generate a random 6-digit alphanumeric code.
        val chars = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        generatedCode = (1..6).map { chars.random() }.joinToString("")

        // 2. Create tvCodes/{code} in Firestore.
        val firestore = FirebaseFirestore.getInstance()
        val docRef = firestore.collection("tvCodes").document(generatedCode)
        val data = hashMapOf(
            "tvUid" to tvUid,
            "createdAt" to FieldValue.serverTimestamp(),
            "status" to "pending"
        )

        try {
            docRef.set(data).await()
        } catch (_: Exception) {
            cleanup()
            onDismiss()
            return@LaunchedEffect
        }

        // 3. Listen for function output: status=linked + customToken.
        listenerRegistration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null || isCompleting) return@addSnapshotListener

            val status = snapshot.getString("status")
            if (status == "linked") {
                val customToken = snapshot.getString("customToken")
                if (!customToken.isNullOrBlank()) {
                    isCompleting = true
                    FirebaseAuth.getInstance()
                        .signInWithCustomToken(customToken)
                        .addOnSuccessListener { authResult ->
                            countdown = 0
                            cleanup()
                            val user = authResult.user
                            onLoginSuccess(
                                user?.uid.orEmpty(),
                                user?.displayName,
                                user?.email,
                                user?.photoUrl?.toString()
                            )
                        }
                        .addOnFailureListener {
                            isCompleting = false
                        }
                }
            }
        }

        // Auto-focus cancel button for easy dismissal.
        cancelFocusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = {
            cleanup()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceDark)
                    .padding(24.dp)
                    .width(320.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_screen_login_with_phone),
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.settings_screen_open_the_kiduyutv_app_on_your_phone_and),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Display the 6-digit code
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardDark)
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .border(2.dp, PrimaryRed, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = generatedCode.chunked(3).joinToString(" "),
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 6.sp
                    )
                }


                Spacer(modifier = Modifier.height(24.dp))

                // Countdown timer display
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(40.dp),
                        color = PrimaryRed,
                        strokeWidth = 3.dp,
                        progress = { countdown / 60f }
                    )
                    Text(
                        text = stringResource(R.string.settings_code_expires_in, countdown),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Cancel Button
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCancelFocused) PrimaryRed else CardDark)
                        .border(
                            width = 1.dp,
                            color = if (isCancelFocused) Color.White else TextTertiary.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .focusRequester(cancelFocusRequester)
                        .clickable(
                            interactionSource = cancelInteractionSource,
                            indication = null,
                            onClick = {
                                cleanup()
                                onDismiss()
                            }
                        )
                        .onKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown &&
                                (keyEvent.key == Key.Enter || keyEvent.key == Key.DirectionCenter)) {
                                cleanup()
                                onDismiss()
                                true
                            } else false
                        }
                        .focusable(interactionSource = cancelInteractionSource),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.medialistfilters_cancel),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// Trakt.tv Section
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Content for the Trakt.tv section.
 * Handles connection status, sign in, and sign out.
 */
@Composable
private fun TraktContent(
    context: Context,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onViewProfileClick: () -> Unit
) {
    val traktAuthManager = remember(context) {
        com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager.getInstance(context)
    }
    val isConnected by traktAuthManager.isTraktAuthenticated.collectAsState()
    val username by traktAuthManager.userName.collectAsState()
    val userAvatarUrl by traktAuthManager.userAvatarUrl.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.mobilesettings_screen_trakt_tv),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .padding(24.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header with icon and status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isConnected) {
                        // Show profile avatar when connected
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(SurfaceDark)
                                .border(2.dp, PrimaryRed, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!userAvatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = userAvatarUrl,
                                    contentDescription = stringResource(R.string.mobiletraktprofile_screen_trakt_profile),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = username?.firstOrNull()?.uppercase() ?: "?",
                                    color = TextPrimary,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfaceDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Column {
                        val displayUsername = username
                        if (isConnected && !displayUsername.isNullOrBlank()) {
                            Text(
                                text = displayUsername,
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_screen_connected_to_trakt_tv),
                                color = Color(0xFF4CAF50),
                                fontSize = 14.sp
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.settings_screen_not_connected),
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_screen_sign_in_to_sync_your_watch_history),
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = TextTertiary.copy(alpha = 0.2f),
                    thickness = 1.dp
                )

                // Description
                Text(
                    text = stringResource(R.string.settings_screen_trakt_tv_automatically_syncs_your_watched) +
                            "Your watch history, watchlist, and collection will be kept up to date.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Action buttons
                if (isConnected) {
                    // View Profile button
                    val viewProfileInteractionSource = remember { MutableInteractionSource() }
                    val isViewProfileFocused by viewProfileInteractionSource.collectIsFocusedAsState()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isViewProfileFocused) PrimaryRed.copy(alpha = 0.8f) else PrimaryRed)
                            .border(
                                width = if (isViewProfileFocused) 2.dp else 0.dp,
                                color = if (isViewProfileFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable(
                                interactionSource = viewProfileInteractionSource,
                                indication = null,
                                onClick = onViewProfileClick
                            )
                            .focusable(interactionSource = viewProfileInteractionSource),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.settings_screen_view_profile),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Disconnect button
                    val disconnectInteractionSource = remember { MutableInteractionSource() }
                    val isDisconnectFocused by disconnectInteractionSource.collectIsFocusedAsState()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (isDisconnectFocused) Color(0xFFB71C1C) else TextTertiary.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                QuitDialog(
                                    context = context,
                                    title = context.getString(R.string.mobilesettings_screen_disconnect_trakt_tv),
                                    message = context.getString(R.string.mobilesettings_screen_are_you_sure_you_want_to_disconnect_your),
                                    positiveButtonText = context.getString(R.string.mobilesettings_screen_disconnect),
                                    negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                                    lottieAnimRes = R.raw.exit,
                                    onNo = {},
                                    onYes = { onSignOutClick() }
                                ).show()
                            }
                            .focusable(interactionSource = disconnectInteractionSource),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.mobilesettings_screen_disconnect),
                            color = Color(0xFFB71C1C),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    // Connect button
                    val connectInteractionSource = remember { MutableInteractionSource() }
                    val isConnectFocused by connectInteractionSource.collectIsFocusedAsState()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isConnectFocused) PrimaryRed.copy(alpha = 0.8f) else PrimaryRed)
                            .border(
                                width = if (isConnectFocused) 2.dp else 0.dp,
                                color = if (isConnectFocused) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable(
                                interactionSource = connectInteractionSource,
                                indication = null,
                                onClick = onSignInClick
                            )
                            .focusable(interactionSource = connectInteractionSource),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.settings_screen_connect_with_trakt_tv),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// Language Section
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Content for the Language section: one focusable row per shipped language.
 * Picking a language recreates the activity so every screen picks up the locale.
 */
@Composable
private fun LanguageContent(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(R.string.settings_section_language),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = stringResource(R.string.language_screen_description),
            color = TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { language ->
                LanguageOptionItem(
                    title = if (language.nativeName.isEmpty()) {
                        stringResource(R.string.language_system_default)
                    } else {
                        language.nativeName
                    },
                    subtitle = stringResource(language.subtitleRes),
                    isSelected = language == selectedLanguage,
                    onClick = { onLanguageSelected(language) }
                )
            }
        }
    }
}

/**
 * Selectable language row. Mirrors [ProviderOptionItem] so remote focus looks
 * the same as the rest of Settings.
 */
@Composable
private fun LanguageOptionItem(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isSelected -> PrimaryRed.copy(alpha = 0.12f)
                    isFocused -> SurfaceDark
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (isSelected || isFocused) 2.dp else 1.dp,
                color = when {
                    isSelected -> PrimaryRed
                    isFocused -> DarkRed.copy(alpha = 0.6f)
                    else -> TextTertiary.copy(alpha = 0.2f)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Language,
            contentDescription = null,
            tint = if (isSelected) PrimaryRed else TextSecondary,
            modifier = Modifier.size(22.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isSelected || isFocused) TextPrimary else TextSecondary,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = subtitle,
                color = TextTertiary,
                fontSize = 12.sp
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Compose Previews
// ─────────────────────────────────────────────────────────────────────────────

@Preview(
    name = "App Settings — idle",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 900,
    heightDp = 600
)
@Composable
private fun PreviewAppSettingsIdle() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(32.dp)
        ) {
            AppSettingsContent(
                context = LocalContext.current,
                isClearingCache = false,
                cacheClearSuccess = false,
                cacheSize = "24.6 MB",
                onClearCacheClick = {},
                isClearingMyList = false,
                myListClearSuccess = false,
                onClearMyListClick = {},
                isClearingCompanies = false,
                companiesClearSuccess = false,
                onClearCompaniesClick = {},
                isClearingNetworks = false,
                networksClearSuccess = false,
                onClearNetworksClick = {},
                isClearingCasts = false,
                castsClearSuccess = false,
                onClearCastsClick = {},
                isClearingWatchHistory = false,
                watchHistoryClearSuccess = false,
                onClearWatchHistoryClick = {},
                // Live TV
                playlistUrl = "https://example.com/playlist.m3u",
                isUpdatingLiveTv = false,
                liveTvUpdateSuccess = false,
                liveTvUpdateError = null,
                isClearingLiveTvCache = false,
                liveTvClearSuccess = false,
                onPlaylistUrlChange = {},
                onUpdateLiveTvClick = {},
                onClearLiveTvCacheClick = {},
                // Scrape Channels
                isScrapingChannels = false,
                scrapeChannelsSuccess = false,
                scrapeChannelsError = null,
                scrapedChannelsCount = 0,
                onScrapeChannelsClick = {},
                onRefreshScrapedChannelsClick = {}
            )
        }
    }
}

@Preview(
    name = "App Settings — cache clearing",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 900,
    heightDp = 600
)
@Composable
private fun PreviewAppSettingsCacheClearing() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(32.dp)
        ) {
            AppSettingsContent(
                context = LocalContext.current,
                isClearingCache = true,
                cacheClearSuccess = false,
                cacheSize = "24.6 MB",
                onClearCacheClick = {},
                isClearingMyList = false,
                myListClearSuccess = false,
                onClearMyListClick = {},
                isClearingCompanies = false,
                companiesClearSuccess = false,
                onClearCompaniesClick = {},
                isClearingNetworks = false,
                networksClearSuccess = false,
                onClearNetworksClick = {},
                isClearingCasts = false,
                castsClearSuccess = false,
                onClearCastsClick = {},
                isClearingWatchHistory = false,
                watchHistoryClearSuccess = false,
                onClearWatchHistoryClick = {},
                // Live TV
                playlistUrl = "https://example.com/playlist.m3u",
                isUpdatingLiveTv = false,
                liveTvUpdateSuccess = false,
                liveTvUpdateError = null,
                isClearingLiveTvCache = false,
                liveTvClearSuccess = false,
                onPlaylistUrlChange = {},
                onUpdateLiveTvClick = {},
                onClearLiveTvCacheClick = {},
                // Scrape Channels
                isScrapingChannels = false,
                scrapeChannelsSuccess = false,
                scrapeChannelsError = null,
                scrapedChannelsCount = 0,
                onScrapeChannelsClick = {},
                onRefreshScrapedChannelsClick = {}
            )
        }
    }
}

@Preview(
    name = "App Settings — all success states",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 900,
    heightDp = 600
)
@Composable
private fun PreviewAppSettingsAllSuccess() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(32.dp)
        ) {
            AppSettingsContent(
                context = LocalContext.current,
                isClearingCache = false,
                cacheClearSuccess = true,
                cacheSize = "0 B",
                onClearCacheClick = {},
                isClearingMyList = false,
                myListClearSuccess = true,
                onClearMyListClick = {},
                isClearingCompanies = false,
                companiesClearSuccess = true,
                onClearCompaniesClick = {},
                isClearingNetworks = false,
                networksClearSuccess = true,
                onClearNetworksClick = {},
                isClearingCasts = false,
                castsClearSuccess = true,
                onClearCastsClick = {},
                isClearingWatchHistory = false,
                watchHistoryClearSuccess = true,
                onClearWatchHistoryClick = {},
                // Live TV
                playlistUrl = "https://example.com/playlist.m3u",
                isUpdatingLiveTv = false,
                liveTvUpdateSuccess = true,
                liveTvUpdateError = null,
                isClearingLiveTvCache = false,
                liveTvClearSuccess = true,
                onPlaylistUrlChange = {},
                onUpdateLiveTvClick = {},
                onClearLiveTvCacheClick = {},
                // Scrape Channels
                isScrapingChannels = false,
                scrapeChannelsSuccess = true,
                scrapeChannelsError = null,
                scrapedChannelsCount = 125,
                onScrapeChannelsClick = {},
                onRefreshScrapedChannelsClick = {}
            )
        }
    }
}

@Preview(
    name = "App Information",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 600,
    heightDp = 600
)
@Composable
private fun PreviewAppInformation() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
                .padding(32.dp)
        ) {
            AppInformationContent(
                appName = "KiduyuTV",
                appDescription = "KiduyuTV is a streaming application that allows you to watch movies and TV shows. " +
                        "Enjoy seamless navigation, high-quality streaming, and a vast library of entertainment.",
                websiteUrl = "https://sflatransport.com/api/",
                onWebsiteClick = {}
            )
        }
    }
}

@Preview(
    name = "App Version",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 600,
    heightDp = 600
)
@Composable
private fun PreviewAppVersion() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
                .padding(32.dp)
        ) {
            AppVersionContent(
                currentVersion = "1.4.2",
                releaseTitle = "Version 1.4.2",
                releaseNotes = AnnotatedString("Fixed some minor bugs and improved performance."),
                isReleaseLoading = false,
                isCheckingForUpdates = false,
                updateCheckResult = null,
                updateAvailable = false,
                isDownloadingUpdate = false,
                downloadProgress = 0,
                onRefreshWhatsNewClick = {},
                onShowReleaseDetails = {},
                onCheckForUpdatesClick = {},
                onDownloadUpdateClick = {}
            )
        }
    }
}

@Preview(
    name = "App Version — Update Available",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 600,
    heightDp = 600
)
@Composable
private fun PreviewAppVersionUpdateAvailable() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
                .padding(32.dp)
        ) {
            AppVersionContent(
                currentVersion = "1.4.2",
                releaseTitle = "Version 1.5.0",
                releaseNotes = AnnotatedString("Fixed some minor bugs and improved performance."),
                isReleaseLoading = false,
                isCheckingForUpdates = false,
                updateCheckResult = "Update available: v1.5.0 (current: v1.4.2)",
                updateAvailable = true,
                isDownloadingUpdate = false,
                downloadProgress = 0,
                onRefreshWhatsNewClick = {},
                onShowReleaseDetails = {},
                onCheckForUpdatesClick = {},
                onDownloadUpdateClick = {}
            )
        }
    }
}

@Preview(
    name = "App Version — Checking",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 600,
    heightDp = 600
)
@Composable
private fun PreviewAppVersionChecking() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
                .padding(32.dp)
        ) {
            AppVersionContent(
                currentVersion = "1.4.2",
                releaseTitle = "Version 1.4.2",
                releaseNotes = AnnotatedString("Fixed some minor bugs and improved performance."),
                isReleaseLoading = false,
                isCheckingForUpdates = true,
                updateCheckResult = null,
                updateAvailable = false,
                isDownloadingUpdate = false,
                downloadProgress = 0,
                onRefreshWhatsNewClick = {},
                onShowReleaseDetails = {},
                onCheckForUpdatesClick = {},
                onDownloadUpdateClick = {}
            )
        }
    }
}

@Preview(
    name = "App Version — Downloading",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 600,
    heightDp = 600
)
@Composable
private fun PreviewAppVersionDownloading() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
                .padding(32.dp)
        ) {
            AppVersionContent(
                currentVersion = "1.4.2",
                releaseTitle = "Version 1.5.0",
                releaseNotes = AnnotatedString("Fixed some minor bugs and improved performance."),
                isReleaseLoading = false,
                isCheckingForUpdates = false,
                updateCheckResult = "Update available: v1.5.0 (current: v1.4.2)",
                updateAvailable = true,
                isDownloadingUpdate = true,
                downloadProgress = 45,
                onRefreshWhatsNewClick = {},
                onShowReleaseDetails = {},
                onCheckForUpdatesClick = {},
                onDownloadUpdateClick = {}
            )
        }
    }
}

@Preview(
    name = "Settings Sidebar",
    showBackground = true,
    backgroundColor = 0xFF0D0D0D,
    widthDp = 320,
    heightDp = 500
)
@Composable
private fun PreviewSettingsSidebar() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(24.dp)
        ) {
            SettingsSidebar(
                selectedSection = SettingsSection.ACCOUNT,
                onSectionSelect = {},
                onBackClick = {},
                accountNavFocusRequester = remember { FocusRequester() },
                modifier = Modifier.width(280.dp)
            )
        }
    }
}

@Preview(
    name = "Single Action Card — idle",
    showBackground = true,
    backgroundColor = 0xFF1A1A1A,
    widthDp = 600,
    heightDp = 160
)
@Composable
private fun PreviewSettingsActionCardIdle() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
                .padding(24.dp)
        ) {
            SettingsActionCard(
                description = "Clear temporary files and database cache to free up space.",
                buttonLabel = "Clear Cache (24.6 MB)",
                isLoading = false,
                loadingLabel = "Clearing...",
                successMessage = "Cache cleared successfully!",
                showSuccess = false,
                icon = Icons.Default.Delete,
                onClick = {}
            )
        }
    }
}

@Preview(
    name = "Single Action Card — loading",
    showBackground = true,
    backgroundColor = 0xFF1A1A1A,
    widthDp = 600,
    heightDp = 160
)
@Composable
private fun PreviewSettingsActionCardLoading() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
                .padding(24.dp)
        ) {
            SettingsActionCard(
                description = "Clear temporary files and database cache to free up space.",
                buttonLabel = "Clear Cache (24.6 MB)",
                isLoading = true,
                loadingLabel = "Clearing...",
                successMessage = "Cache cleared successfully!",
                showSuccess = false,
                icon = Icons.Default.Delete,
                onClick = {}
            )
        }
    }
}

@Preview(
    name = "Single Action Card — success",
    showBackground = true,
    backgroundColor = 0xFF1A1A1A,
    widthDp = 600,
    heightDp = 160
)
@Composable
private fun PreviewSettingsActionCardSuccess() {
    KiduyuTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
                .padding(24.dp)
        ) {
            SettingsActionCard(
                description = "Clear temporary files and database cache to free up space.",
                buttonLabel = "Clear Cache (0 B)",
                isLoading = false,
                loadingLabel = "Clearing...",
                successMessage = "Cache cleared successfully!",
                showSuccess = true,
                icon = Icons.Default.Delete,
                onClick = {}
            )
        }
    }
}
