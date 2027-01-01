package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.mobile

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistRemove
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.firebase.auth.FirebaseAuth
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.StreamProviderManager
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.ui.components.ReleaseDetailsDialog
import com.kiduyuk.klausk.kiduyutv.ui.components.StartAppNativeAdView
import com.kiduyuk.klausk.kiduyutv.ui.components.UpdateChannelDialog
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.findActivity
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamCatalog
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamProviderChoice
import com.kiduyuk.klausk.kiduyutv.ui.screens.trakt.TraktAuthActivity
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.SurfaceDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextTertiary
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AdManager
import com.kiduyuk.klausk.kiduyutv.util.AdsConfigurationManager
import com.kiduyuk.klausk.kiduyutv.util.AppLanguage
import com.kiduyuk.klausk.kiduyutv.util.AppLocale
import com.kiduyuk.klausk.kiduyutv.util.AuthManager
import com.kiduyuk.klausk.kiduyutv.util.ConsentManager
import com.kiduyuk.klausk.kiduyutv.util.QuitDialog
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.SettingsViewModel
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val MOBILE_UNITY_AD_LOAD_TIMEOUT_MS = 5_000L
private const val MOBILE_UNITY_AD_LOAD_POLL_MS = 100L

private fun restartApplication(context: android.content.Context, activity: android.app.Activity?) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
    if (launchIntent == null) {
        Toast.makeText(context, context.getString(R.string.mobilesettings_screen_unable_to_restart_the_app_automatically), Toast.LENGTH_LONG).show()
        return
    }
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    val restartPendingIntent = android.app.PendingIntent.getActivity(
        context,
        0,
        launchIntent,
        android.app.PendingIntent.FLAG_CANCEL_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
    )
    val alarmManager = context.getSystemService(android.content.Context.ALARM_SERVICE)
        as? android.app.AlarmManager
    if (alarmManager != null) {
        alarmManager.set(
            android.app.AlarmManager.RTC,
            System.currentTimeMillis() + 150L,
            restartPendingIntent
        )
    } else {
        context.startActivity(launchIntent)
    }
    activity?.finishAffinity()
    android.os.Process.killProcess(android.os.Process.myPid())
}

private fun String.displayDirectStreamCategory(): String = when (lowercase()) {
    "movies" -> "Movies"
    "tv" -> "TV"
    "moviestv" -> "Movies & TV"
    "anime" -> "Anime"
    else -> this
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileSettingsScreen( 
    onBackClick: () -> Unit,
    onMyListClick: () -> Unit = {},
    onNavigateToTraktProfile: () -> Unit = {},
    onNavigateToLicenses: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val liveTvViewModel: LiveTvViewModel = viewModel()
    val liveTvUiState by liveTvViewModel.uiState.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val myList by MyListManager.myList.collectAsState()
    var showProviderPicker by remember { mutableStateOf(false) }
    var showDirectProviderPicker by remember { mutableStateOf(false) }
    var showDirectStreamEndpointPicker by remember { mutableStateOf(false) }
    var showDirectStreamActivityPicker by remember { mutableStateOf(false) }
    var directProviderOptions by remember { mutableStateOf<List<StreamProviderChoice>>(emptyList()) }
    var endpointOptions by remember {
        mutableStateOf(SettingsManager.getCachedDirectStreamEndpointOptions(context))
    }
    val settingsManager = remember(context) { SettingsManager(context) }

    LaunchedEffect(Unit) {
        directProviderOptions = runCatching {
            withContext(Dispatchers.IO) { StreamCatalog.enabled() }
        }.getOrElse { emptyList() }
    }
    LaunchedEffect(Unit) {
        endpointOptions = SettingsManager.fetchDirectStreamEndpointOptions(context)
        val selectedEndpoint = settingsManager.getDirectStreamEndpoint()
        if (selectedEndpoint != uiState.directStreamEndpoint) {
            viewModel.setDirectStreamEndpoint(context, selectedEndpoint)
        }
    }
    var directStreamEnabled by remember {
        mutableStateOf(settingsManager.isDirectStreamEnabled())
    }
    var directStreamActivityChoice by remember {
        mutableStateOf(settingsManager.getDirectStreamActivityChoice())
    }
    var hide18PlusChannels by remember {
        mutableStateOf(settingsManager.isHide18PlusChannelsEnabled())
    }
    var webSnifferEnabled by remember {
        mutableStateOf(settingsManager.isWebSnifferEnabled())
    }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var showUpdateChannelDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSignInError by remember { mutableStateOf<String?>(null) }
    var showAdLoadingDialog by remember { mutableStateOf(false) }
    var adLoadingMessage by remember { mutableStateOf("Loading a Unity rewarded ad…") }
    var showAdFailureDialog by remember { mutableStateOf(false) }
    var showAdsRestartDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val appLanguage = remember { AppLanguage.fromTag(settingsManager.getAppLanguage()) }

    // Auth state from AuthManager
    val isSignedIn by AuthManager.isSignedIn.collectAsState()
    val userDisplayName by AuthManager.userDisplayName.collectAsState()
    val userEmail by AuthManager.userEmail.collectAsState()
    val userPhotoUrl by AuthManager.userPhotoUrl.collectAsState()
    val userUid by AuthManager.userUid.collectAsState()
    val isAuthLoading by AuthManager.isLoading.collectAsState()
    var disableAds by remember(userUid) { mutableStateOf(settingsManager.isAdsDisabled()) }
    val canDisableAds = userUid == SettingsManager.ADS_DISABLE_AUTHORIZED_UID &&
        settingsManager.canCurrentUserDisableAds()
    fun updateAdsPreference(disabled: Boolean) {
        if (!canDisableAds || disabled == disableAds) return
        settingsManager.setAdsDisabled(disabled)
        disableAds = settingsManager.isAdsDisabled()
        if (disableAds == disabled) showAdsRestartDialog = true
    }
    // TV Login state
    var tvCodeInput by remember { mutableStateOf("") }
    var isAuthorizingTv by remember { mutableStateOf(false) }
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)

    BackHandler(onBack = handleBackClick)

    fun startUnityAdFlow() {
        val adActivity = activity ?: return
        showAdFailureDialog = false
        adLoadingMessage = "Loading a Unity rewarded ad…"
        showAdLoadingDialog = true

        val mainHandler = Handler(Looper.getMainLooper())
        val terminal = AtomicBoolean(false)
        fun finish(success: Boolean) {
            if (!terminal.compareAndSet(false, true)) return
            mainHandler.post {
                showAdLoadingDialog = false
                if (success) {
                    Toast.makeText(context, context.getString(R.string.mobilesettings_screen_thank_you_for_your_support), Toast.LENGTH_SHORT).show()
                } else {
                    showAdFailureDialog = true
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
            val deadline = SystemClock.uptimeMillis() + MOBILE_UNITY_AD_LOAD_TIMEOUT_MS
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
                        mainHandler.postDelayed(this, MOBILE_UNITY_AD_LOAD_POLL_MS)
                    }
                }
            }
            mainHandler.post(poll)
        }

        fun tryUnityInterstitial() {
            if (terminal.get()) return
            if (adActivity.isFinishing || adActivity.isDestroyed ||
                !AdEligibility.canRequestSecondaryAds(adActivity)
            ) {
                finish(false)
                return
            }
            adLoadingMessage = "Unity rewarded ad unavailable. Loading a Unity interstitial…"
            UnityAdManager.preloadAds(adActivity)
            waitForInventory(
                isReady = { UnityAdManager.isInterstitialReady },
                onReady = {
                    Toast.makeText(adActivity, context.getString(R.string.directstream_activity_interstitial_ad_loaded), Toast.LENGTH_LONG).show()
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
                Toast.makeText(adActivity, context.getString(R.string.directstream_activity_rewarded_ad_loaded), Toast.LENGTH_LONG).show()
                UnityAdManager.showRewarded(
                    activity = adActivity,
                    onRewarded = {},
                    onDismissed = { finish(true) },
                    onUnavailable = { mainHandler.post { tryUnityInterstitial() } },
                    ignoreCooldown = true
                )
            },
            onTimeout = { tryUnityInterstitial() }
        )
    }

    // Google Sign-In launcher
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(data)
        
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            account.idToken?.let { token ->
                AuthManager.signInWithGoogle(
                    idToken = token,
                    onSuccess = { user ->
                        Toast.makeText(context, context.getString(R.string.signed_in_as, user.displayName), Toast.LENGTH_SHORT).show()
                    },
                    onFailure = { exception ->
                        showSignInError = exception.message ?: "Sign-in failed"
                    }
                )
            }
        } catch (e: com.google.android.gms.common.api.ApiException) {
            showSignInError = "Sign-in failed (code ${e.statusCode}): ${e.localizedMessage}"
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadSettingsData(context)
        // Initialize the Live TV ViewModel so its favorites prefs are
        // loaded; otherwise getFavoriteChannels() returns an empty list
        // (prefs == null) and settings shows 0 saved.
        liveTvViewModel.initialize(context)
    }

    // Show sign-in error toast
    LaunchedEffect(showSignInError) {
        showSignInError?.let { error ->
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
            showSignInError = null
        }
    }

    // Authorize TV via cPanel API using Firebase ID token.
    fun authorizeTvWithToken(code: String) {
        isAuthorizingTv = true

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            Toast.makeText(context, context.getString(R.string.mobilesettings_screen_you_must_be_signed_in_first), Toast.LENGTH_SHORT).show()
            isAuthorizingTv = false
            return
        }

        user.getIdToken(true)
            .addOnSuccessListener { result ->
                val idToken = result.token
                if (idToken == null) {
                    Toast.makeText(context, context.getString(R.string.mobilesettings_screen_failed_to_get_id_token), Toast.LENGTH_SHORT).show()
                    isAuthorizingTv = false
                    return@addOnSuccessListener
                }

                val jsonBody = JSONObject().apply {
                    put("code", code)
                    put("idToken", idToken)
                }

                val url = "https://sflatransport.com/api/connectTv"
                val requestQueue = Volley.newRequestQueue(context)

                val jsonObjectRequest = JsonObjectRequest(
                    Request.Method.POST,
                    url,
                    jsonBody,
                    {
                        Toast.makeText(context, context.getString(R.string.mobilesettings_screen_tv_authorized_successfully), Toast.LENGTH_SHORT).show()
                        tvCodeInput = ""
                        isAuthorizingTv = false
                    },
                    { error ->
                        val message = try {
                            val responseBody = String(error.networkResponse.data, Charsets.UTF_8)
                            JSONObject(responseBody).optString("error", "Unknown error")
                        } catch (_: Exception) {
                            error.message ?: "Connection failed"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        isAuthorizingTv = false
                    }
                )

                requestQueue.add(jsonObjectRequest)
            }
            .addOnFailureListener { exception ->
                Toast.makeText(context, context.getString(R.string.id_token_error, exception.message), Toast.LENGTH_LONG).show()
                isAuthorizingTv = false
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(context.getString(R.string.settings), color = TextPrimary, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = handleBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = context.getString(R.string.medialist_screen_back), tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundDark)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // ── Account Section ────────────────────────────────────────────────
            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_account)) {
                if (isSignedIn) {
                    // Signed in state - show user info
                    AccountSignedInCard(
                        displayName = userDisplayName ?: "User",
                        email = userEmail ?: "",
                        photoUrl = userPhotoUrl,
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
                                        Toast.makeText(context, context.getString(R.string.mobilesettings_screen_signed_out_successfully), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ).show()
                        },
                        onDeleteAccountClick = { showDeleteAccountDialog = true }
                    )
                } else {
                    // Signed out state - show sign in button
                    AccountSignInCard(
                        onSignInClick = {
                            val signInClient = AuthManager.getGoogleSignInClient()
                            if (signInClient != null) {
                                googleSignInLauncher.launch(signInClient.signInIntent)
                            } else {
                                Toast.makeText(context, context.getString(R.string.mobilesettings_screen_unable_to_start_sign_in), Toast.LENGTH_SHORT).show()
                            }
                        },
                        isLoading = isAuthLoading
                    )
                }

                // ── Telegram Channel Button ─────────────────────────────────────────
                val telegramInteractionSource = remember { MutableInteractionSource() }
                val isTelegramFocused by telegramInteractionSource.collectIsFocusedAsState()

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isTelegramFocused) Color.Red else PrimaryRed)
                        .focusable(interactionSource = telegramInteractionSource)
                        .clickable {
                            val intent = Intent(Intent.ACTION_VIEW, "https://t.me/kiduyutv".toUri())
                            context.startActivity(intent)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = context.getString(R.string.mobilesettings_screen_telegram_channel),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_ads)) {
                SettingsItem(
                    icon = Icons.Default.PrivacyTip,
                    title = context.getString(R.string.mobilesettings_screen_disable_ads),
                    subtitle = when {
                        !canDisableAds -> "Ads are on by default; this setting is locked for this account"
                        disableAds -> "Ads are disabled on this device"
                        else -> "Ads are on; switch on to disable them"
                    },
                    onClick = {
                        updateAdsPreference(!disableAds)
                    },
                    clickEnabled = canDisableAds,
                    trailingContent = {
                        Switch(
                            checked = disableAds,
                            onCheckedChange = ::updateAdsPreference,
                            enabled = canDisableAds,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimaryRed
                            )
                        )
                    }
                )
            }

            // ── TV Login Section (Only if signed in) ───────────────────────────
            if (isSignedIn) {
                Spacer(modifier = Modifier.height(24.dp))
                SettingsGroup(title = context.getString(R.string.mobilesettings_screen_tv_login)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = context.getString(R.string.mobilesettings_screen_authorize_android_tv),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = context.getString(R.string.mobilesettings_screen_enter_the_6_digit_code_shown_on_your_tv_to),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        OutlinedTextField(
                            value = tvCodeInput,
                            onValueChange = { if (it.length <= 6) tvCodeInput = it.uppercase() },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(context.getString(R.string.mobilesettings_screen_6_digit_code)) },
                            placeholder = { Text(stringResource(R.string.trakt_code_placeholder)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val code = tvCodeInput.trim()
                                    if (code.length == 6 && !isAuthorizingTv) {
                                        authorizeTvWithToken(code)
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = PrimaryRed,
                                unfocusedBorderColor = TextTertiary.copy(alpha = 0.3f)
                            ),
                            trailingIcon = {
                                if (isAuthorizingTv) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else if (tvCodeInput.length == 6) {
                                    IconButton(onClick = {
                                        val code = tvCodeInput.trim()
                                        if (code.length == 6 && !isAuthorizingTv) {
                                            authorizeTvWithToken(code)
                                        }
                                    }) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = context.getString(R.string.mobilesettings_screen_authorize), tint = Color.Green)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            if (isSignedIn) {
                Spacer(modifier = Modifier.height(24.dp))
                SettingsGroup(title = context.getString(R.string.mobilesettings_screen_firebase_sync)) {
                    SettingsItem(
                        icon = Icons.Default.Sync,
                        title = context.getString(R.string.mobilesettings_screen_sync_with_firebase),
                        subtitle = when {
                            uiState.isFirebaseSyncing && uiState.firebaseSyncMessage.isNotBlank() -> uiState.firebaseSyncMessage
                            uiState.firebaseSyncSuccess && uiState.firebaseItemsSynced != null -> "Sync complete (${uiState.firebaseItemsSynced} items)"
                            uiState.firebaseSyncSuccess -> "Sync complete"
                            !uiState.firebaseSyncError.isNullOrBlank() -> uiState.firebaseSyncError ?: "Sync failed"
                            else -> "Push local data to Firebase, then run a full sync"
                        },
                        onClick = { viewModel.syncDataWithFirebase(context) },
                        isLoading = uiState.isFirebaseSyncing,
                        isSuccess = uiState.firebaseSyncSuccess,
                        progress = if (uiState.isFirebaseSyncing) {
                            (uiState.firebaseSyncProgress.coerceIn(0, 6) / 6f)
                        } else {
                            null
                        }
                    )
                }

                if (activity != null && ConsentManager.isPrivacyOptionsRequired(context)) {
                    SettingsItem(
                        icon = Icons.Default.PrivacyTip,
                        title = context.getString(R.string.mobilesettings_screen_privacy_options),
                        subtitle = context.getString(R.string.mobilesettings_screen_review_or_update_your_ad_privacy_choices),
                        onClick = {
                            ConsentManager.showPrivacyOptionsForm(activity) { formError ->
                                formError?.let {
                                    Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }

                if (BuildConfig.DEBUG) {
                    SettingsItem(
                        icon = Icons.Default.Info,
                        title = context.getString(R.string.mobilesettings_screen_ad_inspector),
                        subtitle = context.getString(R.string.mobilesettings_screen_open_google_mobile_ads_debugging_tools),
                        onClick = {
                            AdManager.openAdInspector(context) { error ->
                                error?.let {
                                    Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                StartAppNativeAdView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Trakt.tv Section ─────────────────────────────────────────────────
            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_trakt_tv)) {
                TraktSettingsItem(
                    context = context,
                    onSignedIn = { username -> "Connected as $username" },
                    onSignedOut = { "Not connected - tap to sign in" },
                    onSignIn = {
                        val intent = Intent(context, TraktAuthActivity::class.java)
                        context.startActivity(intent)
                    },
                    onSignOut = {
                        TraktAuthManager.getInstance(context).signOut()
                    },
                    onViewProfile = onNavigateToTraktProfile
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── My List Section ──────────────────────────────────────────────────
            SettingsGroup(title = context.getString(R.string.my_list)) {
                SettingsItem(
                    icon = Icons.Default.Bookmark,
                    title = context.getString(R.string.my_list),
                    subtitle = stringResource(R.string.items_saved, myList.size),
                    onClick = onMyListClick
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── My Channels (Favorites) Section ──────────────────────────────────
            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_my_channels)) {
                // Observe the reactive StateFlow so the count updates as
                // favorites are added/removed anywhere in the app.
                val favoriteChannels by liveTvViewModel.favoriteChannels.collectAsState()
                SettingsItem(
                    icon = Icons.Default.PlaylistRemove,
                    title = context.getString(R.string.mobilesettings_screen_clear_local_favorites),
                    subtitle = stringResource(R.string.channels_saved_local, favoriteChannels.size),
                    onClick = {
                        QuitDialog(
                            context = context,
                            title = context.getString(R.string.mobilesettings_screen_clear_local_favorites_2),
                            message = context.getString(R.string.mobilesettings_screen_remove_all_favorite_channels_from_this),
                            positiveButtonText = context.getString(R.string.mobilesearch_screen_clear),
                            negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                            lottieAnimRes = R.raw.exit,
                            onNo = {},
                            onYes = {
                                liveTvViewModel.clearAllLocalFavorites()
                                Toast.makeText(context, context.getString(R.string.mobilesettings_screen_local_favorites_cleared), Toast.LENGTH_SHORT).show()
                            }
                        ).show()
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Spacer(modifier = Modifier.height(24.dp))

            // ── Playback Section ────────────────────────────────────────────────
            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_playback)) {
                SettingsItem(
                    icon = Icons.Default.PlayCircle,
                    title = context.getString(R.string.mobilesettings_screen_direct_stream),
                    subtitle = if (directStreamEnabled)
                        "Native player enabled"
                    else
                        "Use provider selection and WebView",
                    onClick = {
                        directStreamEnabled = !directStreamEnabled
                        settingsManager.setDirectStreamEnabled(directStreamEnabled)
                    },
                    trailingContent = {
                        Switch(
                            checked = directStreamEnabled,
                            onCheckedChange = {
                                directStreamEnabled = it
                                settingsManager.setDirectStreamEnabled(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimaryRed
                            )
                        )
                    }
                )
                SettingsItem(
                    icon = Icons.Default.PlayCircle,
                    title = context.getString(R.string.mobilesettings_screen_direct_stream_player),
                    subtitle = if (directStreamActivityChoice == SettingsManager.DIRECT_STREAM_ACTIVITY_NORMAL)
                        "Normal player"
                    else
                        "Mobile player",
                    onClick = { showDirectStreamActivityPicker = true }
                )
                SettingsItem(
                    icon = Icons.Default.PlayCircle,
                    title = context.getString(R.string.mobilesettings_screen_try_web_sniffer),
                    subtitle = if (webSnifferEnabled)
                        "Capture WebView streams for native playback"
                    else
                        "Continue playing inside the WebView",
                    onClick = {
                        webSnifferEnabled = !webSnifferEnabled
                        settingsManager.setWebSnifferEnabled(webSnifferEnabled)
                    },
                    trailingContent = {
                        Switch(
                            checked = webSnifferEnabled,
                            onCheckedChange = {
                                webSnifferEnabled = it
                                settingsManager.setWebSnifferEnabled(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimaryRed
                            )
                        )
                    }
                )
                SettingsItem(
                    icon = Icons.Default.Public,
                    title = context.getString(R.string.mobilesettings_screen_endpoint_url),
                    subtitle = SettingsManager.endpointDisplayName(uiState.directStreamEndpoint),
                    onClick = { showDirectStreamEndpointPicker = true }
                )
                SettingsItem(
                    icon = Icons.Default.PlayCircle,
                    title = context.getString(R.string.mobilesettings_screen_default_direct_stream_provider),
                    subtitle = if (uiState.defaultDirectStreamProvider == SettingsManager.AUTO) {
                        "All Providers — choose one before this option is removed"
                    } else {
                        "${StreamCatalog.resolve(uiState.defaultDirectStreamProvider).displayName} " +
                            "(used only when compatible)"
                    },
                    onClick = { showDirectProviderPicker = true }
                )
                SettingsItem(
                    icon = Icons.Default.PlayCircle,
                    title = context.getString(R.string.mobilesettings_screen_default_provider),
                    subtitle = if (uiState.defaultProvider == SettingsManager.AUTO)
                        "Ask each time"
                    else
                        uiState.defaultProvider,
                    onClick = { showProviderPicker = true }
                )
                SettingsItem(
                    icon = Icons.Default.SkipNext,
                    title = context.getString(R.string.mobilesettings_screen_auto_skip_segments),
                    subtitle = if (settingsManager.isAutoSkipSegmentsEnabled())
                        "Automatically skip marked segments during playback"
                    else
                        "Require manual skip via the Skip button",
                    onClick = {
                        val enabled = !settingsManager.isAutoSkipSegmentsEnabled()
                        settingsManager.setAutoSkipSegmentsEnabled(enabled)
                    },
                    trailingContent = {
                        Switch(
                            checked = settingsManager.isAutoSkipSegmentsEnabled(),
                            onCheckedChange = {
                                settingsManager.setAutoSkipSegmentsEnabled(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimaryRed
                            )
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Language Section ────────────────────────────────────────────────
            // Picking a language recreates the activity so every screen picks up
            // the new locale.
            SettingsGroup(title = context.getString(R.string.settings_section_language)) {
                SettingsItem(
                    icon = Icons.Default.Language,
                    title = if (appLanguage.nativeName.isEmpty())
                        context.getString(R.string.language_system_default)
                    else
                        appLanguage.nativeName,
                    subtitle = context.getString(appLanguage.subtitleRes),
                    onClick = { showLanguageDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── LiveTv Section ──────────────────────────────────────────────────
            // Settings that control the Live TV catalogue and its visibility.
            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_livetv)) {
                SettingsItem(
                    icon = Icons.Default.Update,
                    title = context.getString(R.string.mobilesettings_screen_refresh_iptv_country_playlists),
                    subtitle = if (liveTvUiState.isCountryPlaylistRefreshing) {
                        val refreshPercent = ((liveTvUiState.countryPlaylistRefreshProgress ?: 0f) * 100f)
                            .toInt()
                            .coerceIn(0, 100)
                        "Updating playlists used by Live TV... $refreshPercent%"
                    } else {
                        "Download the latest country playlists used by Live TV"
                    },
                    onClick = { liveTvViewModel.loadPlaylist(forceRefresh = true) },
                    isLoading = liveTvUiState.isCountryPlaylistRefreshing,
                    progress = liveTvUiState.countryPlaylistRefreshProgress
                )
                SettingsItem(
                    icon = Icons.Default.Tv,
                    title = context.getString(R.string.mobilesettings_screen_hide_18_channels),
                    subtitle = context.getString(R.string.mobilesettings_screen_hide_channels_with_18_in_the_title_from),
                    onClick = {
                        hide18PlusChannels = !hide18PlusChannels
                        liveTvViewModel.setHide18PlusChannels(hide18PlusChannels)
                    },
                    trailingContent = {
                        Switch(
                            checked = hide18PlusChannels,
                            onCheckedChange = {
                                hide18PlusChannels = it
                                liveTvViewModel.setHide18PlusChannels(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimaryRed
                            )
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── App Settings Section ───────────────────────────────────────────
            // Support section with rewarded ad (phone only)
            if (BuildConfig.FLAVOR == "phone") {
                SettingsGroup(title = context.getString(R.string.mobilesettings_screen_support_kiduyutv)) {
                    SettingsItem(
                        icon = Icons.Default.CardGiftcard,
                        title = context.getString(R.string.mobilesettings_screen_watch_an_ad),
                        subtitle = context.getString(R.string.mobilesettings_screen_support_us_by_watching_a_short_ad),
                        onClick = {
                            if (activity != null) {
                                startUnityAdFlow()
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_app_settings)) {
                SettingsItem(
                    icon = Icons.Default.Delete,
                    title = context.getString(R.string.mobilesettings_screen_clear_cache),
                    subtitle = stringResource(R.string.current_cache, uiState.cacheSize),
                    onClick = {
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
                    isLoading = uiState.isClearingCache,
                    isSuccess = uiState.cacheClearSuccess
                )
                SettingsItem(
                    icon = Icons.Default.History,
                    title = context.getString(R.string.mobilesettings_screen_clear_watch_history),
                    subtitle = context.getString(R.string.mobilesettings_screen_remove_all_previously_watched_content),
                    onClick = {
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
                    isLoading = uiState.isClearingWatchHistory,
                    isSuccess = uiState.watchHistoryClearSuccess
                )
                SettingsItem(
                    icon = Icons.Default.PlaylistRemove,
                    title = context.getString(R.string.mobilesettings_screen_clear_my_list),
                    subtitle = context.getString(R.string.mobilesettings_screen_remove_all_items_from_your_favorites),
                    onClick = {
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
                    isLoading = uiState.isClearingMyList,
                    isSuccess = uiState.myListClearSuccess
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Support Section ────────────────────────────────────────────────
            SettingsGroup(title = context.getString(R.string.settings_section_support)) {
                SettingsItem(
                    icon = Icons.Default.Chat,
                    title = context.getString(R.string.settings_screen_contact_support),
                    subtitle = context.getString(R.string.settings_screen_contact_support_subtitle),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, "https://t.me/kiduyutv".toUri())
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── App Information Section ────────────────────────────────────────
            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_app_information)) {
                SettingsItem(
                    icon = Icons.Default.Info,
                    title = context.getString(R.string.phonesignin_activity_about_kiduyutv),
                    subtitle = stringResource(R.string.version_name, BuildConfig.VERSION_NAME),
                    onClick = { /* Could show a dialog */ }
                )
                SettingsItem(
                    icon = Icons.Default.Public,
                    title = context.getString(R.string.mobilesettings_screen_visit_website),
                    subtitle = "https://sflatransport.com/api/",
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, "https://sflatransport.com/api/".toUri())
                        context.startActivity(intent)
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Updates Section ────────────────────────────────────────────────
            SettingsGroup(title = context.getString(R.string.mobilesettings_screen_updates)) {
                SettingsItem(
                    icon = Icons.Default.NewReleases,
                    title = context.getString(R.string.mobilesettings_screen_what_s_new),
                    subtitle = uiState.releaseTitle
                        ?: context.getString(R.string.release_details_view),
                    onClick = {
                        showWhatsNewDialog = true
                        if (uiState.releaseMetadata == null) viewModel.refreshWhatsNew()
                    }
                )
                SettingsItem(
                    icon = Icons.Default.Update,
                    title = context.getString(R.string.mobilesettings_screen_check_for_updates),
                    subtitle = uiState.updateCheckResult ?: "Stay on the latest version",
                    onClick = { viewModel.checkForUpdates(context) },
                    isLoading = uiState.isCheckingForUpdates
                )
                SettingsItem(
                    icon = Icons.Default.SystemUpdate,
                    title = context.getString(R.string.update_channel),
                    subtitle = context.getString(R.string.update_channel_description),
                    onClick = { showUpdateChannelDialog = true },
                    trailingContent = {
                        Text(
                            text = if (uiState.updateChannel == SettingsManager.CHANNEL_BETA) {
                                context.getString(R.string.update_channel_beta)
                            } else {
                                context.getString(R.string.update_channel_stable)
                            },
                            color = TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                )
                if (uiState.updateAvailable) {
                    SettingsItem(
                        icon = Icons.Default.Download,
                        title = if (uiState.isDownloadingUpdate) "Downloading Update..." else "Download Update",
                        subtitle = if (uiState.isDownloadingUpdate) "Progress: ${uiState.downloadProgress}%" else "New version is available",
                        onClick = { viewModel.downloadAndInstallUpdate(context) },
                        isLoading = uiState.isDownloadingUpdate,
                        progress = if (uiState.isDownloadingUpdate) uiState.downloadProgress / 100f else null
                    )
                }
                SettingsItem(
                    icon = Icons.Default.Gavel,
                    title = context.getString(R.string.licenses_entry_title),
                    subtitle = context.getString(R.string.licenses_entry_subtitle),
                    onClick = onNavigateToLicenses
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
            
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.app_version_label, BuildConfig.VERSION_NAME),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAdsRestartDialog) {
        AlertDialog(
            onDismissRequest = { showAdsRestartDialog = false },
            containerColor = CardDark,
            title = {
                Text(context.getString(R.string.mobilesettings_screen_restart_kiduyutv), color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Your ads preference has been saved. Restart the app now to apply the change to ad initialization.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showAdsRestartDialog = false
                    restartApplication(context, activity)
                }) {
                    Text(context.getString(R.string.mobilesettings_screen_restart_now), color = PrimaryRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdsRestartDialog = false }) {
                    Text(context.getString(R.string.mobilesettings_screen_later), color = TextSecondary)
                }
            }
        )
    }

    // ── Language picker ───────────────────────────────────────────────────────
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = CardDark,
            title = {
                Text(
                    context.getString(R.string.language_dialog_title),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AppLanguage.entries.forEach { language ->
                        val isSelected = language == appLanguage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showLanguageDialog = false
                                    activity?.let { AppLocale.apply(it, language) }
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    showLanguageDialog = false
                                    activity?.let { AppLocale.apply(it, language) }
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = PrimaryRed)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (language.nativeName.isEmpty())
                                        context.getString(R.string.language_system_default)
                                    else
                                        language.nativeName,
                                    color = TextPrimary,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = context.getString(language.subtitleRes),
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(context.getString(R.string.medialistfilters_cancel), color = PrimaryRed)
                }
            }
        )
    }

    // ── Direct-stream backend picker ──────────────────────────────────────────
    if (showDirectStreamEndpointPicker) {
        AlertDialog(
            onDismissRequest = { showDirectStreamEndpointPicker = false },
            containerColor = CardDark,
            title = {
                Text(
                    "Endpoint URL",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "Choose the backend used to load provider categories and direct streams.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    endpointOptions.forEach { option ->
                        val isSelected = option.url == uiState.directStreamEndpoint
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.setDirectStreamEndpoint(context, option.url)
                                    showDirectStreamEndpointPicker = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    viewModel.setDirectStreamEndpoint(context, option.url)
                                    showDirectStreamEndpointPicker = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PrimaryRed,
                                    unselectedColor = TextSecondary
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.name,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Text(
                                    text = option.url,
                                    color = TextTertiary,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    softWrap = true
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDirectStreamEndpointPicker = false }) {
                    Text(context.getString(R.string.mobilesettings_screen_done), color = PrimaryRed)
                }
            }
        )
    }

    if (showDirectStreamActivityPicker) {
        AlertDialog(
            onDismissRequest = { showDirectStreamActivityPicker = false },
            containerColor = CardDark,
            title = {
                Text(
                    "Direct Stream Player",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        "Choose which player opens direct streams on this device.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    listOf(
                        SettingsManager.DIRECT_STREAM_ACTIVITY_MOBILE to "Mobile player",
                        SettingsManager.DIRECT_STREAM_ACTIVITY_NORMAL to "Normal player"
                    ).forEach { (choice, label) ->
                        val isSelected = directStreamActivityChoice == choice
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    directStreamActivityChoice = choice
                                    settingsManager.setDirectStreamActivityChoice(choice)
                                    showDirectStreamActivityPicker = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    directStreamActivityChoice = choice
                                    settingsManager.setDirectStreamActivityChoice(choice)
                                    showDirectStreamActivityPicker = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PrimaryRed,
                                    unselectedColor = TextSecondary
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                color = if (isSelected) TextPrimary else TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDirectStreamActivityPicker = false }) {
                    Text(context.getString(R.string.mobilesettings_screen_done), color = PrimaryRed)
                }
            }
        )
    }

    // ── Default direct-stream provider picker ─────────────────────────────────
    if (showDirectProviderPicker) {
        val options = directProviderOptions.ifEmpty { listOf(StreamCatalog.default) }
        AlertDialog(
            onDismissRequest = { showDirectProviderPicker = false },
            containerColor = CardDark,
            title = {
                Text(
                    "Default Direct Stream Provider",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "Provider categories are loaded from the backend. Movies use Movies " +
                            "or Movies & TV providers. TV series use TV or Movies & TV providers. " +
                            "Anime titles use Anime providers only. A default is used only when " +
                            "it matches the title category.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    options.forEach { option ->
                        val optionValue = option.key.ifBlank { SettingsManager.AUTO }
                        val isSelected = optionValue == uiState.defaultDirectStreamProvider
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.setDefaultDirectStreamProvider(context, optionValue)
                                    showDirectProviderPicker = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    viewModel.setDefaultDirectStreamProvider(context, optionValue)
                                    showDirectProviderPicker = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PrimaryRed,
                                    unselectedColor = TextSecondary
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (option.categories.isNotEmpty()) {
                                    "${option.displayName} · " + option.categories.joinToString(" · ") {
                                        it.displayDirectStreamCategory()
                                    }
                                } else {
                                    option.displayName
                                },
                                color = if (isSelected) TextPrimary else TextSecondary,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDirectProviderPicker = false }) {
                    Text(context.getString(R.string.mobilesettings_screen_done), color = PrimaryRed)
                }
            }
        )
    }

    // ── Default PROVIDERSPicker Dialog ────────────────────────────────────────
    if (showProviderPicker) {
        val options = listOf(SettingsManager.AUTO) + StreamProviderManager.getProviderNamesForDevice(isTvDevice = false)
        AlertDialog(
            onDismissRequest = { showProviderPicker = false },
            containerColor = CardDark,
            title = {
                Text(
                    "Default Provider",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "Choose which provider opens automatically when you tap Play. " +
                                "Select \"Auto\" to always see the full list.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    options.forEach { option ->
                        val isSelected = option == uiState.defaultProvider
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.setDefaultProvider(context, option)
                                    showProviderPicker = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    viewModel.setDefaultProvider(context, option)
                                    showProviderPicker = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PrimaryRed,
                                    unselectedColor = TextSecondary
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = option,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (option == SettingsManager.AUTO) {
                                    Text(
                                        "Show provider list each time",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProviderPicker = false }) {
                    Text(context.getString(R.string.mobilesettings_screen_done), color = PrimaryRed)
                }
            }
        )
    }

    // ── What's New Dialog ──────────────────────────────────────────────────────
    if (showWhatsNewDialog) {
        ReleaseDetailsDialog(
            metadata = uiState.releaseMetadata,
            installedVersion = BuildConfig.VERSION_NAME,
            isLoading = uiState.isReleaseLoading,
            isTv = false,
            onDismiss = { showWhatsNewDialog = false },
            onRetry = { viewModel.refreshWhatsNew() },
            onOpenCommit = { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
            }
        )
    }

    // ── Update Channel Dialog ──────────────────────────────────────────────────
    if (showUpdateChannelDialog) {
        UpdateChannelDialog(
            selectedChannel = uiState.updateChannel,
            isTv = false,
            onChannelSelected = { channel ->
                viewModel.setUpdateChannel(context, channel)
                showUpdateChannelDialog = false
            },
            onDismiss = { showUpdateChannelDialog = false }
        )
    }

    // ── Delete Account Dialog ───────────────────────────────────────────────────
    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = CardDark,
            title = {
                Text(
                    "Delete Account?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "This will permanently delete your account and all associated data. This action cannot be undone.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        AuthManager.deleteAccount(
                            onSuccess = {
                                Toast.makeText(context, context.getString(R.string.mobilesettings_screen_account_deleted_successfully), Toast.LENGTH_SHORT).show()
                            },
                            onFailure = { exception ->
                                Toast.makeText(context, context.getString(R.string.failed_to_delete_account, exception.message), Toast.LENGTH_LONG).show()
                            }
                        )
                    }
                ) {
                    Text(context.getString(R.string.mobilesettings_screen_delete), color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(context.getString(R.string.medialistfilters_cancel), color = PrimaryRed)
                }
            }
        )
    }

    if (showAdLoadingDialog) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = CardDark,
            title = {
                Text(
                    "Ad loading",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = PrimaryRed,
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        adLoadingMessage,
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            },
            confirmButton = {}
        )
    }
    if (showAdFailureDialog) {
        AlertDialog(
            onDismissRequest = { showAdFailureDialog = false },
            containerColor = CardDark,
            title = {
                Text(
                    "Ad failed",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "The Unity rewarded and interstitial ads could not be loaded or shown. Please try again.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { startUnityAdFlow() }) {
                    Text(context.getString(R.string.mobilesettings_screen_try_again), color = PrimaryRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdFailureDialog = false }) {
                    Text(context.getString(R.string.medialistfilters_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AccountSignInCard(
    onSignInClick: () -> Unit,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Google Icon placeholder
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SurfaceDark),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(32.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = stringResource(R.string.mobilesettings_screen_not_signed_in),
            color = TextSecondary,
            fontSize = 14.sp
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = stringResource(R.string.mobilesettings_screen_sign_in_to_sync_your_data_across_devices),
            color = TextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Sign in with Google button
        Button(
            onClick = onSignInClick,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
            shape = RoundedCornerShape(8.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Login,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.mobilesettings_screen_sign_in_with_google))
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile photo or placeholder
            if (photoUrl != null) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = stringResource(R.string.mobilesettings_screen_profile_photo),
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(PrimaryRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName.firstOrNull()?.uppercase() ?: "U",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = email,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Sign out button
        OutlinedButton(
            onClick = onSignOutClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = TextPrimary
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.mobilesettings_screen_sign_out_2))
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Delete account button
        TextButton(
            onClick = onDeleteAccountClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColors(
                contentColor = Color.Red
            )
        ) {
            Icon(
                imageVector = Icons.Default.DeleteForever,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.mobilesettings_screen_delete_account))
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            color = PrimaryRed,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isLoading: Boolean = false,
    isSuccess: Boolean = false,
    progress: Float? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    clickEnabled: Boolean = true
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLoading && clickEnabled) { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            if (trailingContent != null) {
                trailingContent()
            } else if (isLoading && progress == null) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PrimaryRed, strokeWidth = 2.dp)
            } else if (isSuccess) {
                Icon(Icons.Default.Check, contentDescription = stringResource(R.string.traktauthtv_screen_success), tint = Color.Green, modifier = Modifier.size(20.dp))
            } else if (progress == null) {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                color = PrimaryRed,
                trackColor = SurfaceDark,
            )
        }
    }
}

@Composable
private fun TraktSettingsItem(
    context: android.content.Context,
    onSignedIn: @Composable (String) -> String,
    onSignedOut: @Composable () -> String,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onViewProfile: () -> Unit
) {
    val traktAuthManager = remember(context) { TraktAuthManager.getInstance(context) }
    val isConnected by traktAuthManager.isTraktAuthenticated.collectAsState()
    val username by traktAuthManager.userName.collectAsState()
    val userAvatarUrl by traktAuthManager.userAvatarUrl.collectAsState()

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Main Trakt.tv row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (isConnected) {
                        QuitDialog(
                            context = context,
                            title = context.getString(R.string.mobilesettings_screen_disconnect_trakt_tv),
                            message = context.getString(R.string.mobilesettings_screen_are_you_sure_you_want_to_disconnect_your),
                            positiveButtonText = context.getString(R.string.mobilesettings_screen_disconnect),
                            negativeButtonText = context.getString(R.string.medialistfilters_cancel),
                            lottieAnimRes = R.raw.exit,
                            onNo = {},
                            onYes = { onSignOut() }
                        ).show()
                    } else {
                        onSignIn()
                    }
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceDark),
                contentAlignment = Alignment.Center
            ) {
                if (isConnected && !userAvatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = userAvatarUrl,
                        contentDescription = stringResource(R.string.mobilesettings_screen_trakt_avatar),
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Sync,
                        contentDescription = null,
                        tint = if (isConnected) Color(0xFF4CAF50) else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Trakt.tv",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    when {
                        isConnected && !username.isNullOrBlank() -> "Connected as $username"
                        isConnected -> "Connected to Trakt.tv"
                        else -> "Not connected - tap to sign in"
                    },
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        // View Profile option (only when connected)
        if (isConnected) {
            HorizontalDivider(
                color = TextTertiary.copy(alpha = 0.1f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onViewProfile() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceDark),
                    contentAlignment = Alignment.Center
                ) {
                    if (!userAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userAvatarUrl,
                            contentDescription = stringResource(R.string.mobilesettings_screen_trakt_avatar),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "View Profile",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "See your Trakt profile details",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
