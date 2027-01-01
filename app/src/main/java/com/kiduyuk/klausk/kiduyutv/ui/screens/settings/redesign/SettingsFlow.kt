package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.StreamProviderManager
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.findActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamCatalog
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamProviderChoice
import com.kiduyuk.klausk.kiduyutv.ui.screens.trakt.TraktAuthActivity
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.AppLanguage
import com.kiduyuk.klausk.kiduyutv.util.AppLocale
import com.kiduyuk.klausk.kiduyutv.util.AuthManager
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import com.kiduyuk.klausk.kiduyutv.util.DirectStreamEndpoint
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.SettingsViewModel
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val AD_LOAD_TIMEOUT_MS = 5_000L
private const val AD_LOAD_POLL_MS = 100L
private const val TOAST_DURATION_MS = 2_000L

/**
 * Phone and tablet settings built from the KiduyuTV redesign: a stack of pages
 * (Home, Account, Playback, Live TV, Storage & data, Updates & about) with bottom
 * sheets for every picker and confirmation.
 */
@Composable
fun SettingsFlow(
    onBackClick: () -> Unit,
    onMyListClick: () -> Unit,
    onNavigateToTraktProfile: () -> Unit,
    onNavigateToLicenses: () -> Unit,
    onNavigateToLiveTv: () -> Unit,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val settingsManager = remember(context) { SettingsManager(context) }
    val traktAuthManager = remember(context) { TraktAuthManager.getInstance(context) }
    val liveTvViewModel: LiveTvViewModel = viewModel()

    val uiState by viewModel.uiState.collectAsState()
    val liveTvUiState by liveTvViewModel.uiState.collectAsState()
    val myList by MyListManager.myList.collectAsState()
    val favouriteChannels by liveTvViewModel.favoriteChannels.collectAsState()
    val isSignedIn by AuthManager.isSignedIn.collectAsState()
    val userDisplayName by AuthManager.userDisplayName.collectAsState()
    val userEmail by AuthManager.userEmail.collectAsState()
    val userPhotoUrl by AuthManager.userPhotoUrl.collectAsState()
    val traktConnected by traktAuthManager.isTraktAuthenticated.collectAsState()
    val traktUserName by traktAuthManager.userName.collectAsState()
    val traktAvatarUrl by traktAuthManager.userAvatarUrl.collectAsState()

    var pagePath by rememberSaveable(
        stateSaver = listSaver<List<String>, String>(save = { it }, restore = { it })
    ) {
        mutableStateOf(listOf(SettingsPage.Home.id))
    }
    val currentPage = SettingsPage.fromId(pagePath.lastOrNull().orEmpty())
    var sheet by remember { mutableStateOf<SettingsSheet?>(null) }
    var toastText by remember { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    var adsDisabled by remember { mutableStateOf(settingsManager.isAdsDisabled()) }
    var appLanguage by remember { mutableStateOf(AppLanguage.fromTag(settingsManager.getAppLanguage())) }
    var playerChoice by remember { mutableStateOf(settingsManager.getDirectStreamActivityChoice()) }
    var endpointOptions by remember {
        mutableStateOf(SettingsManager.getCachedDirectStreamEndpointOptions(context))
    }
    var directProviderOptions by remember { mutableStateOf<List<StreamProviderChoice>>(emptyList()) }
    var adLoading by remember { mutableStateOf(false) }
    var adLoadingMessage by remember { mutableStateOf("") }
    var adFailure by remember { mutableStateOf(false) }

    fun openPage(page: SettingsPage) {
        query = ""
        pagePath = if (page == SettingsPage.Home) {
            listOf(SettingsPage.Home.id)
        } else {
            pagePath + page.id
        }
    }

    fun popPage() {
        if (pagePath.size > 1) {
            pagePath = pagePath.dropLast(1)
        } else {
            onBackClick()
        }
    }

    BackHandler {
        when {
            sheet != null -> sheet = null
            else -> popPage()
        }
    }

    LaunchedEffect(toastText) {
        if (toastText != null) {
            delay(TOAST_DURATION_MS)
            toastText = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadSettingsData(context)
        liveTvViewModel.initialize(context)
    }

    LaunchedEffect(Unit) {
        endpointOptions = SettingsManager.fetchDirectStreamEndpointOptions(context)
        val savedEndpoint = settingsManager.getDirectStreamEndpoint()
        if (savedEndpoint != uiState.directStreamEndpoint) {
            viewModel.setDirectStreamEndpoint(context, savedEndpoint)
        }
    }

    LaunchedEffect(Unit) {
        directProviderOptions = runCatching {
            withContext(Dispatchers.IO) { StreamCatalog.enabled() }
        }.getOrElse { emptyList() }
    }

    // ── Google sign-in ───────────────────────────────────────────────────────
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn
            .getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            account.idToken?.let { token ->
                AuthManager.signInWithGoogle(
                    idToken = token,
                    onSuccess = { user ->
                        Toast.makeText(
                            context,
                            context.getString(R.string.signed_in_as, user.displayName),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onFailure = { exception ->
                        Toast.makeText(
                            context,
                            exception.message ?: context.getString(R.string.settings2_sign_in_failed_generic),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
        } catch (e: com.google.android.gms.common.api.ApiException) {
            Toast.makeText(
                context,
                context.getString(R.string.settings2_sign_in_failed, e.statusCode),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun startGoogleSignIn() {
        val client = AuthManager.getGoogleSignInClient()
        if (client != null) {
            googleSignInLauncher.launch(client.signInIntent)
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.mobilesettings_screen_unable_to_start_sign_in),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // ── Optional Unity ad, unchanged from the previous settings screen ───────
    fun runAdFlow() {
        val adActivity = activity ?: return
        adFailure = false
        adLoadingMessage = context.getString(R.string.settings2_ad_loading)
        adLoading = true

        val mainHandler = Handler(Looper.getMainLooper())
        val terminal = AtomicBoolean(false)
        fun finish(success: Boolean) {
            if (!terminal.compareAndSet(false, true)) return
            mainHandler.post {
                adLoading = false
                if (success) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.mobilesettings_screen_thank_you_for_your_support),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    adFailure = true
                }
            }
        }

        if (!AdsConfigurationManager.isEnabled(AdsConfigurationManager.Network.UNITY_ADS) ||
            !AdEligibility.canRequestSecondaryAds(adActivity)
        ) {
            finish(false)
            return
        }

        fun waitForInventory(isReady: () -> Boolean, onReady: () -> Unit, onTimeout: () -> Unit) {
            val deadline = SystemClock.uptimeMillis() + AD_LOAD_TIMEOUT_MS
            val poll = object : Runnable {
                override fun run() {
                    if (terminal.get()) return
                    if (adActivity.isFinishing || adActivity.isDestroyed ||
                        !AdEligibility.canRequestSecondaryAds(adActivity)
                    ) {
                        finish(false)
                        return
                    }
                    if (isReady()) {
                        onReady()
                    } else if (SystemClock.uptimeMillis() >= deadline) {
                        onTimeout()
                    } else {
                        mainHandler.postDelayed(this, AD_LOAD_POLL_MS)
                    }
                }
            }
            mainHandler.post(poll)
        }

        fun tryInterstitial() {
            if (terminal.get()) return
            if (adActivity.isFinishing || adActivity.isDestroyed ||
                !AdEligibility.canRequestSecondaryAds(adActivity)
            ) {
                finish(false)
                return
            }
            adLoadingMessage = context.getString(R.string.settings2_ad_loading_fallback)
            UnityAdManager.preloadAds(adActivity)
            waitForInventory(
                isReady = { UnityAdManager.isInterstitialReady },
                onReady = {
                    Toast.makeText(
                        adActivity,
                        context.getString(R.string.directstream_activity_interstitial_ad_loaded),
                        Toast.LENGTH_LONG
                    ).show()
                    UnityAdManager.showInterstitial(
                        activity = adActivity,
                        onDismissed = { finish(true) },
                        onUnavailable = { finish(false) },
                        ignoreCooldown = true
                    )
                },
                onTimeout = { finish(false) }
            )
        }

        UnityAdManager.preloadAds(adActivity)
        waitForInventory(
            isReady = { UnityAdManager.isRewardedReady },
            onReady = {
                Toast.makeText(
                    adActivity,
                    context.getString(R.string.directstream_activity_rewarded_ad_loaded),
                    Toast.LENGTH_LONG
                ).show()
                UnityAdManager.showRewarded(
                    activity = adActivity,
                    onRewarded = {},
                    onDismissed = { finish(true) },
                    onUnavailable = { mainHandler.post { tryInterstitial() } },
                    ignoreCooldown = true
                )
            },
            onTimeout = { tryInterstitial() }
        )
    }

    // ── Derived presentation state ───────────────────────────────────────────
    val canDisableAds = settingsManager.canCurrentUserDisableAds()
    val displayName = when {
        isSignedIn && !userDisplayName.isNullOrBlank() -> userDisplayName.orEmpty()
        isSignedIn && !userEmail.isNullOrBlank() -> userEmail.orEmpty().substringBefore('@')
        else -> stringResource(R.string.settings2_not_signed_in)
    }
    val email = if (isSignedIn) userEmail.orEmpty() else ""
    val state = SettingsScreenState(
        displayName = displayName,
        email = email,
        photoUrl = if (isSignedIn) userPhotoUrl else null,
        initials = initialsOf(if (isSignedIn) userDisplayName ?: userEmail else null),
        signedIn = isSignedIn,
        myListCount = myList.size,
        favouriteCount = favouriteChannels.size,
        traktConnected = traktConnected,
        traktUserName = traktUserName,
        traktAvatarUrl = traktAvatarUrl,
        syncedItems = if (uiState.firebaseSyncSuccess) uiState.firebaseItemsSynced else null,
        cacheSize = uiState.cacheSize,
        channelLabel = stringResource(
            if (uiState.updateChannel == SettingsManager.CHANNEL_BETA) {
                R.string.update_channel_beta
            } else {
                R.string.update_channel_stable
            }
        ),
        versionName = BuildConfig.VERSION_NAME,
        adsDisabled = adsDisabled,
        canDisableAds = canDisableAds,
        showWatchAd = BuildConfig.FLAVOR == "phone",
        privacyOptionsRequired = ConsentManager.isPrivacyOptionsRequired(context),
        languageLabel = if (appLanguage.tag.isBlank()) {
            stringResource(R.string.language_system_default)
        } else {
            appLanguage.nativeName
        },
        playerChoice = playerChoice
    )

    val host = SettingsPageHost(
        state = state,
        openPage = ::openPage,
        showSheet = { sheet = it },
        toast = { toastText = it },
        openMyList = onMyListClick,
        openLiveTv = onNavigateToLiveTv,
        openTraktProfile = onNavigateToTraktProfile,
        openLicenses = onNavigateToLicenses,
        startUpdateDownload = { viewModel.downloadAndInstallUpdate(context) },
        watchAd = { runAdFlow() },
        openTelegram = {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, "https://t.me/kiduyutv".toUri())
                )
            }
        },
        syncFirebase = { viewModel.syncDataWithFirebase(context) },
        startTraktLogin = {
            context.startActivity(Intent(context, TraktAuthActivity::class.java))
        },
        setAdsDisabled = { disabled ->
            if (canDisableAds && disabled != adsDisabled) {
                settingsManager.setAdsDisabled(disabled)
                adsDisabled = settingsManager.isAdsDisabled()
                if (adsDisabled == disabled) sheet = SettingsSheet.RestartForAds
            }
        },
        openPrivacyOptions = {
            val currentActivity = activity
            if (currentActivity != null) {
                ConsentManager.showPrivacyOptionsForm(currentActivity) { formError ->
                    formError?.let {
                        Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    )

    val searchHits = remember(context) { settingsSearchIndex(context) }
    val results = remember(query, searchHits) {
        if (query.isBlank()) {
            emptyList()
        } else {
            searchHits.filter { it.label.contains(query.trim(), ignoreCase = true) }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(SettingsColors.Background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SettingsHeader(
                    title = stringResource(currentPage.titleRes),
                    onBack = if (pagePath.size > 1) ({ popPage() }) else null,
                    backDescription = stringResource(R.string.medialist_screen_back)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
            ) {
                when (currentPage) {
                    SettingsPage.Home -> SettingsHomePage(
                        host = host,
                        uiState = uiState,
                        query = query,
                        onQueryChange = { query = it },
                        results = results,
                        onResultClick = { page ->
                            if (page == SettingsPage.Licenses) {
                                query = ""
                                onNavigateToLicenses()
                            } else {
                                openPage(page)
                            }
                        }
                    )
                    SettingsPage.Account -> SettingsAccountPage(
                        host = host,
                        uiState = uiState,
                        onGoogleSignIn = ::startGoogleSignIn
                    )
                    SettingsPage.Playback -> SettingsPlaybackPage(
                        host = host,
                        uiState = uiState,
                        settings = settingsManager
                    )
                    SettingsPage.LiveTv -> SettingsLiveTvPage(
                        host = host,
                        liveTvUiState = liveTvUiState,
                        settings = settingsManager,
                        onRefreshPlaylists = { liveTvViewModel.loadPlaylist(forceRefresh = true) },
                        onHide18PlusChanged = { liveTvViewModel.setHide18PlusChannels(it) }
                    )
                    SettingsPage.Storage -> SettingsStoragePage(
                        host = host,
                        uiState = uiState,
                        onOpenAdInspector = {
                            AdManager.openAdInspector(context) { error ->
                                error?.let {
                                    Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                    SettingsPage.Updates -> SettingsUpdatesPage(
                        host = host,
                        uiState = uiState,
                        onCheckForUpdates = { viewModel.checkForUpdates(context) },
                        onRefreshWhatsNew = { viewModel.refreshWhatsNew() }
                    )
                    SettingsPage.Licenses -> SettingsLicensesPage(onBackClick = ::popPage)
                }
            }
        }

        toastText?.let { SettingsToast(it) }
    }

    when (val active = sheet) {
        null -> Unit
        SettingsSheet.TraktDisconnect -> SettingsConfirmSheet(
            title = stringResource(R.string.settings2_trakt_disconnect_title),
            message = stringResource(R.string.settings2_trakt_disconnect_message),
            confirmLabel = stringResource(R.string.settings2_trakt_disconnect_action),
            confirmWord = null,
            onConfirm = {
                traktAuthManager.signOut()
                sheet = null
                toastText = context.getString(R.string.settings2_trakt_disconnected)
            },
            onDismiss = { sheet = null }
        )
        SettingsSheet.SignOut -> SettingsConfirmSheet(
            title = stringResource(R.string.settings2_sign_out_title),
            message = stringResource(R.string.settings2_sign_out_message),
            confirmLabel = stringResource(R.string.settings2_row_sign_out),
            confirmWord = null,
            onConfirm = {
                sheet = null
                AuthManager.signOut {
                    toastText = context.getString(R.string.settings2_signed_out)
                }
            },
            onDismiss = { sheet = null }
        )
        SettingsSheet.DeleteAccount -> SettingsConfirmSheet(
            title = stringResource(R.string.settings2_delete_title),
            message = stringResource(R.string.settings2_delete_message),
            confirmLabel = stringResource(R.string.settings2_row_delete),
            confirmWord = DELETE_CONFIRMATION_WORD,
            onConfirm = {
                sheet = null
                AuthManager.deleteAccount(
                    onSuccess = {
                        toastText = context.getString(R.string.mobilesettings_screen_account_deleted_successfully)
                    },
                    onFailure = { exception ->
                        toastText = exception.message
                    }
                )
            },
            onDismiss = { sheet = null }
        )
        SettingsSheet.ClearCache -> SettingsConfirmSheet(
            title = stringResource(R.string.settings2_clear_cache_title),
            message = stringResource(R.string.settings2_clear_cache_message, state.cacheSize),
            confirmLabel = stringResource(R.string.settings2_row_clear_cache),
            confirmWord = null,
            onConfirm = {
                sheet = null
                viewModel.clearCache(context)
                toastText = context.getString(R.string.settings2_done)
            },
            onDismiss = { sheet = null }
        )
        SettingsSheet.ClearHistory -> SettingsConfirmSheet(
            title = stringResource(R.string.settings2_clear_history_title),
            message = stringResource(R.string.settings2_clear_history_message),
            confirmLabel = stringResource(R.string.settings2_clear_history_action),
            confirmWord = null,
            onConfirm = {
                sheet = null
                viewModel.clearWatchHistory()
                toastText = context.getString(R.string.settings2_done)
            },
            onDismiss = { sheet = null }
        )
        SettingsSheet.ClearMyList -> SettingsConfirmSheet(
            title = stringResource(R.string.settings2_clear_list_title),
            message = stringResource(R.string.settings2_clear_list_message, state.myListCount),
            confirmLabel = stringResource(R.string.settings2_clear_list_action),
            confirmWord = null,
            onConfirm = {
                sheet = null
                viewModel.clearMyList()
                toastText = context.getString(R.string.settings2_done)
            },
            onDismiss = { sheet = null }
        )
        SettingsSheet.ClearFavourites -> SettingsConfirmSheet(
            title = stringResource(R.string.settings2_clear_favourites_title),
            message = stringResource(R.string.settings2_clear_favourites_message, state.favouriteCount),
            confirmLabel = stringResource(R.string.settings2_clear_favourites_action),
            confirmWord = null,
            onConfirm = {
                sheet = null
                liveTvViewModel.clearAllLocalFavorites()
                toastText = context.getString(R.string.settings2_done)
            },
            onDismiss = { sheet = null }
        )
        SettingsSheet.TvSignIn -> SettingsTvSignInSheet(
            onDismiss = { sheet = null },
            onAuthorized = { sheet = null }
        )
        SettingsSheet.RestartForAds -> SettingsRestartForAdsSheet(
            onRestart = {
                sheet = null
                restartApplication(context, activity)
            },
            onLater = { sheet = null }
        )
        SettingsSheet.WhatsNew -> SettingsSheet(onDismiss = { sheet = null }) {
            SettingsSheetTitle(stringResource(R.string.settings2_row_whats_new))
            uiState.releaseMetadata?.tag?.takeIf { it.isNotBlank() }?.let { SettingsNote(it) }
            when {
                uiState.isReleaseLoading -> Text(
                    text = stringResource(R.string.settings2_whats_new_loading),
                    color = SettingsColors.Muted,
                    fontSize = 13.sp
                )
                uiState.releaseNotes != null -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = uiState.releaseNotes!!,
                        color = SettingsColors.Muted,
                        fontSize = 13.sp
                    )
                }
                else -> SettingsNote(stringResource(R.string.settings2_whats_new_empty))
            }
            SettingsButton(
                text = stringResource(R.string.settings2_got_it),
                onClick = { sheet = null },
                style = SettingsButtonStyle.Primary
            )
        }
        is SettingsSheet.Picker -> {
            val picker = pickerContent(
                kind = active.kind,
                context = context,
                playerChoice = playerChoice,
                currentEndpoint = uiState.directStreamEndpoint,
                currentDirectProvider = uiState.defaultDirectStreamProvider,
                currentWebProvider = uiState.defaultProvider,
                endpointOptions = endpointOptions,
                directProviderOptions = directProviderOptions,
                language = appLanguage,
                updateChannel = uiState.updateChannel
            )
            SettingsPickerSheet(
                title = picker.title,
                help = picker.help,
                options = picker.options,
                selectedValue = picker.selectedValue,
                showFilters = active.kind == PickerKind.DirectProvider,
                searchPlaceholder = picker.searchPlaceholder,
                onSelect = { value ->
                    when (active.kind) {
                        PickerKind.Player -> {
                            settingsManager.setDirectStreamActivityChoice(value)
                            playerChoice = settingsManager.getDirectStreamActivityChoice()
                        }
                        PickerKind.Server -> viewModel.setDirectStreamEndpoint(context, value)
                        PickerKind.DirectProvider -> viewModel.setDefaultDirectStreamProvider(context, value)
                        PickerKind.WebProvider -> viewModel.setDefaultProvider(context, value)
                        PickerKind.Language -> {
                            val selected = AppLanguage.fromTag(value)
                            appLanguage = selected
                            activity?.let { AppLocale.apply(it, selected) }
                        }
                        PickerKind.UpdateChannel -> viewModel.setUpdateChannel(context, value)
                    }
                    sheet = null
                    toastText = context.getString(R.string.settings2_saved)
                },
                onDismiss = { sheet = null }
            )
        }
    }

    if (adLoading) {
        SettingsSheet(onDismiss = {}) {
            SettingsSheetTitle(stringResource(R.string.settings2_ad_loading_title))
            Row(
                modifier = Modifier.padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = SettingsColors.Red,
                    strokeWidth = 3.dp
                )
                Text(adLoadingMessage, color = SettingsColors.Muted, fontSize = 14.sp)
            }
        }
    }

    if (adFailure) {
        SettingsSheet(onDismiss = { adFailure = false }) {
            SettingsSheetTitle(stringResource(R.string.settings2_ad_failed_title))
            SettingsNote(stringResource(R.string.settings2_ad_failed_note))
            SettingsButton(
                text = stringResource(R.string.settings2_try_again),
                onClick = { adFailure = false; runAdFlow() },
                style = SettingsButtonStyle.Primary
            )
            SettingsButton(
                text = stringResource(R.string.medialistfilters_cancel),
                onClick = { adFailure = false },
                style = SettingsButtonStyle.Surface
            )
        }
    }
}

private const val DELETE_CONFIRMATION_WORD = "DELETE"

private class PickerContent(
    val title: String,
    val help: String?,
    val options: List<SettingsPickerOption>,
    val selectedValue: String,
    val searchPlaceholder: String? = null
)

private fun pickerContent(
    kind: PickerKind,
    context: Context,
    playerChoice: String,
    currentEndpoint: String,
    currentDirectProvider: String,
    currentWebProvider: String,
    endpointOptions: List<DirectStreamEndpoint>,
    directProviderOptions: List<StreamProviderChoice>,
    language: AppLanguage,
    updateChannel: String
): PickerContent = when (kind) {
    PickerKind.Player -> PickerContent(
        title = context.getString(R.string.settings2_picker_player_title),
        help = context.getString(R.string.settings2_picker_player_help),
        options = listOf(
            SettingsPickerOption(
                value = SettingsManager.DIRECT_STREAM_ACTIVITY_MOBILE,
                title = context.getString(R.string.settings2_player_mobile)
            ),
            SettingsPickerOption(
                value = SettingsManager.DIRECT_STREAM_ACTIVITY_NORMAL,
                title = context.getString(R.string.settings2_player_normal)
            )
        ),
        selectedValue = playerChoice
    )
    PickerKind.Server -> PickerContent(
        title = context.getString(R.string.settings2_picker_server_title),
        help = context.getString(R.string.settings2_picker_server_help),
        options = endpointOptions.map { endpoint ->
            SettingsPickerOption(
                value = endpoint.url,
                title = endpoint.name,
                subtitle = endpoint.url
            )
        },
        selectedValue = currentEndpoint
    )
    PickerKind.DirectProvider -> PickerContent(
        title = context.getString(R.string.settings2_picker_direct_provider_title),
        help = context.getString(R.string.settings2_picker_direct_provider_help),
        options = directProviderOptions.ifEmpty { listOf(StreamCatalog.default) }.map { choice ->
            SettingsPickerOption(
                value = choice.key.ifBlank { SettingsManager.AUTO },
                title = choice.displayName,
                subtitle = choice.categories.joinToString(" · "),
                categories = choice.categories,
                isAggregate = choice.key.isBlank()
            )
        },
        selectedValue = currentDirectProvider
    )
    PickerKind.WebProvider -> PickerContent(
        title = context.getString(R.string.settings2_picker_web_provider_title),
        help = context.getString(R.string.settings2_picker_web_provider_help),
        options = listOf(
            SettingsPickerOption(
                value = SettingsManager.AUTO,
                title = context.getString(R.string.settings2_provider_ask),
                subtitle = context.getString(R.string.settings2_provider_ask_subtitle)
            )
        ) + StreamProviderManager.getProviderNamesForDevice(isTvDevice = false).map { name ->
            SettingsPickerOption(value = name, title = name)
        },
        selectedValue = currentWebProvider
    )
    PickerKind.Language -> PickerContent(
        title = context.getString(R.string.settings2_picker_language_title),
        help = null,
        searchPlaceholder = context.getString(
            R.string.settings2_picker_search_languages,
            AppLanguage.entries.size
        ),
        options = AppLanguage.entries.map { entry ->
            SettingsPickerOption(
                value = entry.tag,
                title = if (entry.tag.isBlank()) {
                    context.getString(R.string.language_system_default)
                } else {
                    entry.nativeName
                },
                subtitle = context.getString(entry.subtitleRes)
            )
        },
        selectedValue = language.tag
    )
    PickerKind.UpdateChannel -> PickerContent(
        title = context.getString(R.string.update_channel),
        help = context.getString(R.string.update_channel_description),
        options = listOf(
            SettingsPickerOption(
                value = SettingsManager.CHANNEL_STABLE,
                title = context.getString(R.string.update_channel_stable),
                subtitle = context.getString(R.string.update_channel_stable_description)
            ),
            SettingsPickerOption(
                value = SettingsManager.CHANNEL_BETA,
                title = context.getString(R.string.update_channel_beta),
                subtitle = context.getString(R.string.update_channel_beta_description)
            )
        ),
        selectedValue = updateChannel
    )
}

private fun settingsSearchIndex(context: Context): List<SettingsSearchHit> = listOf(
    SettingsSearchHit(context.getString(R.string.settings2_row_direct_stream), SettingsPage.Playback),
    SettingsSearchHit(context.getString(R.string.settings2_row_player), SettingsPage.Playback),
    SettingsSearchHit(context.getString(R.string.settings2_row_sniffer), SettingsPage.Playback),
    SettingsSearchHit(context.getString(R.string.settings2_row_server), SettingsPage.Playback),
    SettingsSearchHit(context.getString(R.string.settings2_row_direct_provider), SettingsPage.Playback),
    SettingsSearchHit(context.getString(R.string.settings2_row_web_provider), SettingsPage.Playback),
    SettingsSearchHit(context.getString(R.string.settings2_row_auto_skip), SettingsPage.Playback),
    SettingsSearchHit(context.getString(R.string.settings2_row_refresh_playlists), SettingsPage.LiveTv),
    SettingsSearchHit(context.getString(R.string.settings2_row_hide18), SettingsPage.LiveTv),
    SettingsSearchHit(context.getString(R.string.settings2_row_favourites), SettingsPage.LiveTv),
    SettingsSearchHit(context.getString(R.string.settings2_row_language), SettingsPage.Home),
    SettingsSearchHit(context.getString(R.string.settings2_row_firebase), SettingsPage.Account),
    SettingsSearchHit(context.getString(R.string.settings2_trakt_tv), SettingsPage.Account),
    SettingsSearchHit(context.getString(R.string.settings2_row_tv_login), SettingsPage.Account),
    SettingsSearchHit(context.getString(R.string.settings2_row_sign_out), SettingsPage.Account),
    SettingsSearchHit(context.getString(R.string.settings2_row_delete), SettingsPage.Account),
    SettingsSearchHit(context.getString(R.string.settings2_row_clear_cache), SettingsPage.Storage),
    SettingsSearchHit(context.getString(R.string.settings2_row_clear_history), SettingsPage.Storage),
    SettingsSearchHit(context.getString(R.string.settings2_row_clear_list), SettingsPage.Storage),
    SettingsSearchHit(context.getString(R.string.settings2_row_clear_favourites), SettingsPage.Storage),
    SettingsSearchHit(context.getString(R.string.settings2_row_disable_ads), SettingsPage.Home),
    SettingsSearchHit(context.getString(R.string.settings2_row_check_updates), SettingsPage.Updates),
    SettingsSearchHit(context.getString(R.string.settings2_row_whats_new), SettingsPage.Updates),
    SettingsSearchHit(context.getString(R.string.settings2_row_channel), SettingsPage.Updates),
    SettingsSearchHit(context.getString(R.string.settings2_row_licenses), SettingsPage.Licenses)
)

private fun initialsOf(raw: String?): String {
    val parts = raw?.trim()?.split(' ')?.filter { it.isNotBlank() }.orEmpty()
    val initials = parts.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
    return initials.ifBlank { "K" }
}

/** Relaunches the app through the alarm manager, then kills this process. */
private fun restartApplication(context: Context, activity: android.app.Activity?) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
    if (launchIntent == null) {
        Toast.makeText(
            context,
            context.getString(R.string.mobilesettings_screen_unable_to_restart_the_app_automatically),
            Toast.LENGTH_LONG
        ).show()
        return
    }
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    val restartPendingIntent = PendingIntent.getActivity(
        context,
        0,
        launchIntent,
        PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    if (alarmManager != null) {
        alarmManager.set(AlarmManager.RTC, System.currentTimeMillis() + 150L, restartPendingIntent)
    } else {
        context.startActivity(launchIntent)
    }
    activity?.finishAffinity()
    Process.killProcess(Process.myPid())
}
